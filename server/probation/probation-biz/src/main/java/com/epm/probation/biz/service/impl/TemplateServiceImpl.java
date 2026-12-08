package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.common.jdbc.provider.Page;
import com.epm.probation.api.dto.TemplateDTO;
import com.epm.probation.api.dto.TemplateMetricDTO;
import com.epm.probation.api.dto.TemplateNodeDTO;
import com.epm.probation.api.dto.query.TemplateQuery;
import com.epm.probation.api.entity.Metric;
import com.epm.probation.api.entity.MetricCategory;
import com.epm.probation.api.entity.MetricScoreCond;
import com.epm.probation.api.entity.MetricScoreRule;
import com.epm.probation.api.entity.Template;
import com.epm.probation.api.entity.TemplateCategory;
import com.epm.probation.api.entity.TemplateMetric;
import com.epm.probation.api.entity.TemplateNode;
import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.EvalModeEnum;
import com.epm.probation.api.enums.ExecutorTypeEnum;
import com.epm.probation.api.enums.MetricTypeEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.enums.NotifyTargetEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;
import com.epm.probation.api.enums.ScoreModeEnum;
import com.epm.probation.api.vo.MetricCondVO;
import com.epm.probation.api.vo.MetricRuleVO;
import com.epm.probation.api.vo.TemplateMetricVO;
import com.epm.probation.api.vo.TemplateNodeVO;
import com.epm.probation.api.vo.TemplateVO;
import com.epm.probation.biz.domain.ConfigCodeGenerator;
import com.epm.probation.biz.domain.ScoreStandardBuilder;
import com.epm.probation.biz.domain.TemplateRuleChecker;
import com.epm.probation.biz.mapper.TemplateMapper;
import com.epm.probation.biz.mapper.TemplateMetricMapper;
import com.epm.probation.biz.mapper.TemplateNodeMapper;
import com.epm.probation.biz.service.IMetricCategoryService;
import com.epm.probation.biz.service.IMetricDictService;
import com.epm.probation.biz.service.IMetricService;
import com.epm.probation.biz.service.ITemplateCategoryService;
import com.epm.probation.biz.service.ITemplateService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 评估模板服务实现
 *
 * <p>发布新版本与指标一致，固定三步且同事务：旧版降级 → 插新版 → 子表（环节、指标）
 * 挂到新版本行。**漏第三步不会报错**，模板能读出来但没有任何评估内容，
 * 员工匹配后直到汇算才会发现得分为 0。
 */
@Service
@AllArgsConstructor
public class TemplateServiceImpl extends ServiceImpl<TemplateMapper, Template> implements ITemplateService {

    /**
     * 模板编码前缀，形如 {@code MB202611210001}
     */
    private static final String TEMPLATE_CODE_PREFIX = "MB";

    /**
     * 通知对象落库分隔符
     */
    private static final String NOTIFY_SEPARATOR = ",";

    /**
     * 评分标准文案分隔符：一条规则的文案占一行
     */
    private static final String STANDARD_SEPARATOR = "\n";

    /**
     * 分类、指标、字典都属于其他聚合，注入服务；环节与指标项是本聚合内部数据，用 Mapper
     */
    private final ITemplateCategoryService templateCategoryService;

    private final IMetricService metricService;

    private final IMetricCategoryService metricCategoryService;

    private final IMetricDictService dictService;

    private final TemplateNodeMapper nodeMapper;

    private final TemplateMetricMapper templateMetricMapper;

    @Override
    public IPage<TemplateVO> pageList(TemplateQuery query) {
        IPage<Template> pages = page(Page.create(query), Wrappers.<Template>lambdaQuery()
                // 只查当前版：历史版对用户不可见，列表出现同名多条会让人无法选择
                .eq(Template::getIsCurrent, IntConst.ONE)
                .eq(ObjUtil.isNotEmpty(query.getCategoryId()), Template::getCategoryId, query.getCategoryId())
                .like(StrUtil.isNotBlank(query.getTemplateName()), Template::getTemplateName, query.getTemplateName())
                .eq(ObjUtil.isNotEmpty(query.getStatus()), Template::getStatus, query.getStatus())
                .orderByDesc(Template::getUpdateTime));

        Map<Long, String> categoryNames = loadCategoryNames(pages.getRecords());
        return pages.convert(item -> toVo(item, categoryNames.get(item.getCategoryId())));
    }

    @Override
    public TemplateVO detail(Long id) {
        Template template = getById(id);
        if (template == null) {
            throw new ServiceException("模板不存在或已删除");
        }
        TemplateCategory category = templateCategoryService.getById(template.getCategoryId());
        TemplateVO vo = toVo(template, category == null ? null : category.getCategoryName());
        vo.setNodes(loadNodeVos(template.getId()));
        vo.setMetrics(loadMetricVos(template.getId()));
        vo.setWeightTotal(sumWeight(vo.getMetrics()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(TemplateDTO body) {
        if (templateCategoryService.getById(body.getCategoryId()) == null) {
            throw new ServiceException("模板分类不存在或已删除");
        }

        Template current = null;
        if (ObjUtil.isNotEmpty(body.getId())) {
            current = getById(body.getId());
            if (current == null) {
                throw new ServiceException("模板不存在或已删除");
            }
            if (!IntConst.ONE.equals(current.getIsCurrent())) {
                throw new ServiceException("只能编辑当前版本，历史版本不可修改");
            }
        }

        // 新增模板默认添加全部可添加环节【需求 4.2】
        List<TemplateNodeDTO> nodes = body.getNodes() == null || body.getNodes().isEmpty()
                ? defaultNodes() : body.getNodes();
        Map<Long, Metric> metricMap = loadMetrics(body.getMetrics());
        Set<Long> keptMetricIds = current == null
                ? Collections.emptySet() : loadMetricIds(current.getId());

        // 一次性收集全部问题，避免 HR 改一处提交一次
        List<String> errors = new ArrayList<>(TemplateRuleChecker.checkNodes(nodes));
        errors.addAll(TemplateRuleChecker.checkMetrics(body.getMetrics(), metricMap, keptMetricIds));
        if (!errors.isEmpty()) {
            throw new ServiceException(String.join("；", errors));
        }

        String name = body.getTemplateName().trim();
        if (current == null) {
            String code = ConfigCodeGenerator.generate(TEMPLATE_CODE_PREFIX);
            Template entity = new Template();
            entity.setId(IdWorker.getId());
            // 新建时 configKey 与展示编码相同，后续版本只保留 configKey，编码不再重新生成
            entity.setConfigKey(code);
            entity.setTemplateCode(code);
            entity.setVersion(IntConst.ONE);
            entity.setIsCurrent(IntConst.ONE);
            entity.setStatus(IntConst.ONE);
            entity.setRefCount(IntConst.ZERO);
            applyFields(entity, body, name);
            save(entity);
            insertNodes(entity.getId(), nodes);
            insertMetrics(entity.getId(), body.getMetrics(), metricMap);
            return true;
        }

        // 第 1 步：旧版降级。按 configKey 而不是 id，防止历史数据里同一 key 有多个当前版
        update(null, Wrappers.<Template>lambdaUpdate()
                .set(Template::getIsCurrent, null)
                .eq(Template::getConfigKey, current.getConfigKey())
                .eq(Template::getIsCurrent, IntConst.ONE));

        // 第 2 步：插入新版本行。引用计数归零——已匹配方案仍指向旧版本，不会自动升级
        Template next = new Template();
        next.setId(IdWorker.getId());
        next.setConfigKey(current.getConfigKey());
        next.setTemplateCode(current.getTemplateCode());
        next.setVersion(current.getVersion() + IntConst.ONE);
        next.setIsCurrent(IntConst.ONE);
        next.setStatus(current.getStatus());
        next.setRefCount(IntConst.ZERO);
        applyFields(next, body, name);
        save(next);

        // 第 3 步：子表挂到新版本行
        insertNodes(next.getId(), nodes);
        insertMetrics(next.getId(), body.getMetrics(), metricMap);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatus(Long id, Integer status) {
        if (!IntConst.ZERO.equals(status) && !IntConst.ONE.equals(status)) {
            throw new ServiceException("模板状态只能是启用或停用");
        }
        Template template = getById(id);
        if (template == null) {
            throw new ServiceException("模板不存在或已删除");
        }
        if (!IntConst.ONE.equals(template.getIsCurrent())) {
            throw new ServiceException("只能操作当前版本，历史版本不可修改");
        }
        Template update = new Template();
        update.setId(id);
        update.setStatus(status);
        return updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        for (Long id : ids) {
            Template template = getById(id);
            if (template == null) {
                continue;
            }
            // 引用计数按版本统计，只看当前版会漏掉「刚发布新版本、方案还钉着旧版本」的情况
            long referenced = count(Wrappers.<Template>lambdaQuery()
                    .eq(Template::getConfigKey, template.getConfigKey())
                    .gt(Template::getRefCount, IntConst.ZERO));
            if (referenced > IntConst.ZERO) {
                throw new ServiceException("模板[" + template.getTemplateName() + "]已被方案引用，不能删除");
            }
        }
        // 逻辑删除前把 is_current 置空，释放唯一键 (config_key, is_current)
        for (Long id : ids) {
            update(null, Wrappers.<Template>lambdaUpdate()
                    .set(Template::getIsCurrent, null)
                    .eq(Template::getId, id));
        }
        return removeByIds(ids);
    }

    /**
     * 默认环节：本期可添加的两类各一条
     *
     * <p>执行人取业务上最常见的组合：目标确认由直属上级确认，结果确认由被评估人确认。
     * 需求只规定「默认添加全部可添加环节」，未规定默认执行人，落库前由 HR 在页面上调整。
     *
     * @return 默认环节列表
     */
    private List<TemplateNodeDTO> defaultNodes() {
        TemplateNodeDTO target = new TemplateNodeDTO();
        target.setNodeType(NodeTypeEnum.TARGET_CONFIRM);
        target.setExecutorType(ExecutorTypeEnum.DIRECT_LEADER);

        TemplateNodeDTO result = new TemplateNodeDTO();
        result.setNodeType(NodeTypeEnum.RESULT_CONFIRM);
        result.setExecutorType(ExecutorTypeEnum.EMPLOYEE);
        return List.of(target, result);
    }

    /**
     * 写入环节
     *
     * @param templateId 模板版本行id
     * @param nodes      环节入参
     */
    private void insertNodes(Long templateId, List<TemplateNodeDTO> nodes) {
        for (TemplateNodeDTO dto : nodes) {
            boolean specified = ExecutorTypeEnum.SPECIFIED == dto.getExecutorType();
            TemplateNode node = new TemplateNode();
            node.setId(IdWorker.getId());
            node.setTemplateId(templateId);
            node.setNodeType(dto.getNodeType().getCode());
            node.setExecutorType(dto.getExecutorType().getCode());
            // 非指定人员时清空人员字段：残留的 id 会让人误以为环节由某个具体人执行
            node.setExecutorId(specified ? dto.getExecutorId() : null);
            node.setExecutorName(specified ? dto.getExecutorName() : null);
            node.setNotifyTargets(joinNotifyTargets(dto.getNotifyTargets()));
            node.setSortNo(dto.getSortNo() == null ? defaultNodeSort(dto.getNodeType()) : dto.getSortNo());
            nodeMapper.insert(node);
        }
    }

    /**
     * 写入评估内容
     *
     * @param templateId 模板版本行id
     * @param metrics    指标入参
     * @param metricMap  指标id到实体的映射
     */
    private void insertMetrics(Long templateId, List<TemplateMetricDTO> metrics, Map<Long, Metric> metricMap) {
        int index = 0;
        for (TemplateMetricDTO dto : metrics) {
            Metric metric = metricMap.get(dto.getMetricId());
            MetricTypeEnum type = metric == null ? null : MetricTypeEnum.of(metric.getMetricType());
            TemplateMetric entity = new TemplateMetric();
            entity.setId(IdWorker.getId());
            entity.setTemplateId(templateId);
            entity.setMetricId(dto.getMetricId());
            // 加减分项不参与权重分配：即使前端传了 0 也统一存 null，避免列表里出现无意义的 0.00
            entity.setWeight(MetricTypeEnum.EVALUATION == type ? dto.getWeight() : null);
            entity.setSortNo(dto.getSortNo() == null ? index : dto.getSortNo());
            templateMetricMapper.insert(entity);
            index++;
        }
    }

    /**
     * 拼接通知对象码值串
     *
     * @param targets 通知对象，允许为空
     * @return 形如 {@code "1,3"}；为空返回 null，与「未配置通知」区分于空串
     */
    private String joinNotifyTargets(List<NotifyTargetEnum> targets) {
        if (targets == null || targets.isEmpty()) {
            return null;
        }
        return targets.stream()
                .distinct()
                .map(item -> String.valueOf(item.getCode()))
                .collect(Collectors.joining(NOTIFY_SEPARATOR));
    }

    /**
     * 环节默认顺序
     *
     * @param nodeType 环节类型
     * @return 目标确认=1，结果确认=2
     */
    private int defaultNodeSort(NodeTypeEnum nodeType) {
        return NodeTypeEnum.TARGET_CONFIRM == nodeType ? IntConst.ONE : IntConst.TWO;
    }

    /**
     * 把入参中的可变字段写入实体
     *
     * @param template 目标实体
     * @param body     入参
     * @param name     已去空的模板名称
     */
    private void applyFields(Template template, TemplateDTO body, String name) {
        template.setCategoryId(body.getCategoryId());
        template.setTemplateName(name);
        template.setDescription(body.getDescription());
    }

    /**
     * 批量加载指标实体，含历史版本行
     *
     * <p>不能只查当前版：模板可能仍引用旧版本指标，继续编辑保存时这些 id 也要能解析出来。
     *
     * @param metrics 指标入参
     * @return 指标id到实体的映射
     */
    private Map<Long, Metric> loadMetrics(List<TemplateMetricDTO> metrics) {
        Set<Long> ids = metrics.stream()
                .map(TemplateMetricDTO::getMetricId)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return metricService.listByIds(ids).stream()
                .collect(Collectors.toMap(Metric::getId, item -> item, (a, b) -> a));
    }

    /**
     * 加载当前版本已引用的指标id
     *
     * @param templateId 模板版本行id
     * @return 指标id集合
     */
    private Set<Long> loadMetricIds(Long templateId) {
        return templateMetricMapper.selectList(Wrappers.<TemplateMetric>lambdaQuery()
                        .eq(TemplateMetric::getTemplateId, templateId))
                .stream()
                .map(TemplateMetric::getMetricId)
                .collect(Collectors.toSet());
    }

    /**
     * 批量加载分类名称
     *
     * @param templates 模板列表
     * @return 分类id到名称的映射
     */
    private Map<Long, String> loadCategoryNames(List<Template> templates) {
        Set<Long> categoryIds = templates.stream()
                .map(Template::getCategoryId)
                .filter(ObjUtil::isNotEmpty)
                .collect(Collectors.toSet());
        if (categoryIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return templateCategoryService.listByIds(categoryIds).stream()
                .collect(Collectors.toMap(TemplateCategory::getId, TemplateCategory::getCategoryName));
    }

    /**
     * 加载环节展示对象
     *
     * @param templateId 模板版本行id
     * @return 环节列表，按顺序升序
     */
    private List<TemplateNodeVO> loadNodeVos(Long templateId) {
        List<TemplateNode> nodes = nodeMapper.selectList(Wrappers.<TemplateNode>lambdaQuery()
                .eq(TemplateNode::getTemplateId, templateId)
                .orderByAsc(TemplateNode::getSortNo));
        List<TemplateNodeVO> result = new ArrayList<>(nodes.size());
        for (TemplateNode node : nodes) {
            NodeTypeEnum nodeType = NodeTypeEnum.of(node.getNodeType());
            ExecutorTypeEnum executorType = ExecutorTypeEnum.of(node.getExecutorType());
            List<NotifyTargetEnum> targets = NotifyTargetEnum.parse(node.getNotifyTargets());

            TemplateNodeVO vo = new TemplateNodeVO();
            vo.setNodeType(nodeType);
            vo.setNodeTypeName(nodeType == null ? null : nodeType.getDesc());
            vo.setExecutorType(executorType);
            vo.setExecutorTypeName(executorType == null ? null : executorType.getDesc());
            vo.setExecutorId(node.getExecutorId());
            vo.setExecutorName(node.getExecutorName());
            vo.setNotifyTargets(targets);
            vo.setNotifyTargetNames(targets.stream().map(NotifyTargetEnum::getDesc).toList());
            vo.setSortNo(node.getSortNo());
            result.add(vo);
        }
        return result;
    }

    /**
     * 加载评估内容展示对象
     *
     * <p>指标名称、计分上限、评分标准一律读指标版本行，模板不冗余：
     * 冗余后改指标名称，模板页会长期显示旧名，排查时无法判断哪个才是生效值。
     *
     * @param templateId 模板版本行id
     * @return 指标项列表，按顺序升序
     */
    private List<TemplateMetricVO> loadMetricVos(Long templateId) {
        List<TemplateMetric> items = templateMetricMapper.selectList(Wrappers.<TemplateMetric>lambdaQuery()
                .eq(TemplateMetric::getTemplateId, templateId)
                .orderByAsc(TemplateMetric::getSortNo));
        if (items.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> metricIds = items.stream().map(TemplateMetric::getMetricId).collect(Collectors.toSet());
        Map<Long, Metric> metricMap = metricService.listByIds(metricIds).stream()
                .collect(Collectors.toMap(Metric::getId, item -> item, (a, b) -> a));

        Map<Long, String> categoryNames = loadMetricCategoryNames(metricMap.values());
        Map<Long, List<MetricScoreRule>> rulesByMetric = loadRules(metricIds);
        Map<Long, List<MetricScoreCond>> condsByRule = loadConds(rulesByMetric.values().stream()
                .flatMap(List::stream)
                .toList());
        Map<String, String> dictNames = loadDictNames(condsByRule.values());

        List<TemplateMetricVO> result = new ArrayList<>(items.size());
        for (TemplateMetric item : items) {
            Metric metric = metricMap.get(item.getMetricId());
            TemplateMetricVO vo = new TemplateMetricVO();
            vo.setMetricId(item.getMetricId());
            vo.setWeight(item.getWeight());
            vo.setSortNo(item.getSortNo());
            if (metric == null) {
                // 指标行被物理删除或数据迁移丢失时仍要展示，否则整张模板详情打不开
                vo.setMetricName("指标已不存在（id=" + item.getMetricId() + "）");
                result.add(vo);
                continue;
            }

            MetricTypeEnum type = MetricTypeEnum.of(metric.getMetricType());
            List<MetricScoreRule> rules = rulesByMetric.getOrDefault(metric.getId(), Collections.emptyList());
            List<MetricRuleVO> ruleVos = rules.stream()
                    .map(rule -> toRuleVo(rule, condsByRule.getOrDefault(rule.getId(), Collections.emptyList()), dictNames))
                    .toList();

            vo.setMetricConfigKey(metric.getConfigKey());
            vo.setMetricVersion(metric.getVersion());
            vo.setCategoryId(metric.getCategoryId());
            vo.setCategoryName(categoryNames.get(metric.getCategoryId()));
            vo.setMetricName(metric.getMetricName());
            vo.setMetricDesc(metric.getMetricDesc());
            vo.setMetricType(type);
            vo.setMetricTypeName(type == null ? null : type.getDesc());
            vo.setEvalModeName(EvalModeEnum.LOCKED.getDesc());
            vo.setScoreModeName(ScoreModeEnum.LOCKED.getDesc());
            vo.setScoreCap(metric.getScoreCap());
            vo.setRules(ruleVos);
            vo.setStandardText(ruleVos.stream()
                    .map(MetricRuleVO::getStandardText)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining(STANDARD_SEPARATOR)));
            vo.setMetricRefs(buildMetricRefs(rules, condsByRule, dictNames));
            result.add(vo);
        }
        return result;
    }

    /**
     * 汇总评估项权重
     *
     * @param metrics 指标项列表
     * @return 权重合计，没有评估项时为 0
     */
    private BigDecimal sumWeight(List<TemplateMetricVO> metrics) {
        if (metrics == null) {
            return BigDecimal.ZERO;
        }
        return metrics.stream()
                .filter(item -> MetricTypeEnum.EVALUATION == item.getMetricType())
                .map(TemplateMetricVO::getWeight)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * 加载指标分类名称
     *
     * @param metrics 指标列表
     * @return 分类id到名称的映射
     */
    private Map<Long, String> loadMetricCategoryNames(Iterable<Metric> metrics) {
        Set<Long> categoryIds = new LinkedHashSet<>();
        for (Metric metric : metrics) {
            if (ObjUtil.isNotEmpty(metric.getCategoryId())) {
                categoryIds.add(metric.getCategoryId());
            }
        }
        if (categoryIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return metricCategoryService.listByIds(categoryIds).stream()
                .collect(Collectors.toMap(MetricCategory::getId, MetricCategory::getCategoryName));
    }

    /**
     * 批量加载指标的得分规则
     *
     * @param metricIds 指标id集合
     * @return 指标id到规则列表的映射，规则按序号升序
     */
    private Map<Long, List<MetricScoreRule>> loadRules(Set<Long> metricIds) {
        List<MetricScoreRule> rules = metricService.listRules(metricIds);
        return rules.stream().collect(Collectors.groupingBy(MetricScoreRule::getMetricId,
                LinkedHashMap::new, Collectors.toList()));
    }

    /**
     * 批量加载规则条件
     *
     * @param rules 规则列表
     * @return 规则id到条件列表的映射，条件按序号升序
     */
    private Map<Long, List<MetricScoreCond>> loadConds(Iterable<MetricScoreRule> rules) {
        Set<Long> ruleIds = new LinkedHashSet<>();
        for (MetricScoreRule rule : rules) {
            ruleIds.add(rule.getId());
        }
        if (ruleIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<MetricScoreCond> conds = metricService.listConds(ruleIds);
        return conds.stream().collect(Collectors.groupingBy(MetricScoreCond::getRuleId,
                LinkedHashMap::new, Collectors.toList()));
    }

    /**
     * 加载考核数据名称
     *
     * @param conds 条件列表
     * @return 编码到名称的映射；字典未导入时为空，展示层回退为编码
     */
    private Map<String, String> loadDictNames(Iterable<List<MetricScoreCond>> conds) {
        Set<String> codes = new LinkedHashSet<>();
        for (List<MetricScoreCond> list : conds) {
            for (MetricScoreCond cond : list) {
                codes.add(cond.getMetricCode());
            }
        }
        if (codes.isEmpty()) {
            return Collections.emptyMap();
        }
        return dictService.nameMap(codes);
    }

    /**
     * 组装规则的展示对象与评分标准文案
     *
     * @param rule      规则实体
     * @param conds     规则下的条件
     * @param dictNames 考核数据名称映射
     * @return 规则展示对象
     */
    private MetricRuleVO toRuleVo(MetricScoreRule rule, List<MetricScoreCond> conds, Map<String, String> dictNames) {
        SatisfyModeEnum mode = SatisfyModeEnum.of(rule.getSatisfyMode());
        List<MetricCondVO> condVos = conds.stream()
                .map(cond -> toCondVo(cond, dictNames))
                .toList();

        MetricRuleVO vo = new MetricRuleVO();
        vo.setRuleSeq(rule.getRuleSeq());
        vo.setSatisfyMode(mode);
        vo.setSatisfyModeName(mode == null ? null : mode.getDesc());
        vo.setScore(rule.getScore());
        vo.setConds(condVos);
        vo.setStandardText(ScoreStandardBuilder.build(rule.getScore(), mode, conds.stream()
                .map(cond -> new ScoreStandardBuilder.Condition(
                        dictNames.getOrDefault(cond.getMetricCode(), cond.getMetricCode()),
                        CompareOperatorEnum.of(cond.getOperator()),
                        cond.getThresholdNum(), cond.getThresholdText()))
                .toList()));
        return vo;
    }

    /**
     * 条件实体转展示对象
     *
     * @param cond      条件实体
     * @param dictNames 考核数据名称映射
     * @return 条件展示对象
     */
    private MetricCondVO toCondVo(MetricScoreCond cond, Map<String, String> dictNames) {
        CompareOperatorEnum operator = CompareOperatorEnum.of(cond.getOperator());
        MetricCondVO vo = new MetricCondVO();
        vo.setCondSeq(cond.getCondSeq());
        vo.setMetricCode(cond.getMetricCode());
        vo.setMetricName(dictNames.getOrDefault(cond.getMetricCode(), cond.getMetricCode()));
        vo.setOperator(operator);
        vo.setOperatorSymbol(operator == null ? null : operator.getSymbol());
        vo.setThresholdNum(cond.getThresholdNum());
        vo.setThresholdText(cond.getThresholdText());
        return vo;
    }

    /**
     * 生成关联考核数据展示串
     *
     * <p>格式按需求 4.2：{@code ${数据}：${获取方式}}，每项一条。获取方式取字典的
     * {@code fetch_mode}，字典未导入时只显示数据编码。
     *
     * @param rules     该指标的规则
     * @param condsByRule 规则id到条件的映射
     * @param dictNames 编码到名称的映射
     * @return 去重后的展示串
     */
    private List<String> buildMetricRefs(List<MetricScoreRule> rules,
                                         Map<Long, List<MetricScoreCond>> condsByRule,
                                         Map<String, String> dictNames) {
        Set<String> codes = new LinkedHashSet<>();
        for (MetricScoreRule rule : rules) {
            for (MetricScoreCond cond : condsByRule.getOrDefault(rule.getId(), Collections.emptyList())) {
                codes.add(cond.getMetricCode());
            }
        }
        if (codes.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, String> fetchModes = dictService.fetchModeMap(codes);

        return codes.stream()
                .map(code -> {
                    String name = dictNames.getOrDefault(code, code);
                    String fetchMode = fetchModes.get(code);
                    return StrUtil.isBlank(fetchMode) ? name : name + "：" + fetchMode;
                })
                .toList();
    }

    /**
     * 实体转列表项
     *
     * @param template     模板实体
     * @param categoryName 分类名称
     * @return 列表项
     */
    private TemplateVO toVo(Template template, String categoryName) {
        TemplateVO vo = new TemplateVO();
        vo.setId(template.getId());
        vo.setConfigKey(template.getConfigKey());
        vo.setVersion(template.getVersion());
        vo.setTemplateCode(template.getTemplateCode());
        vo.setCategoryId(template.getCategoryId());
        vo.setCategoryName(categoryName);
        vo.setTemplateName(template.getTemplateName());
        vo.setDescription(template.getDescription());
        vo.setStatus(template.getStatus());
        vo.setRefCount(template.getRefCount());
        vo.setUpdateTime(template.getUpdateTime());
        return vo;
    }
}
