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
import com.epm.probation.api.dto.MetricCondDTO;
import com.epm.probation.api.dto.MetricDTO;
import com.epm.probation.api.dto.MetricRuleDTO;
import com.epm.probation.api.dto.query.MetricQuery;
import com.epm.probation.api.entity.Metric;
import com.epm.probation.api.entity.MetricCategory;
import com.epm.probation.api.entity.MetricScoreCond;
import com.epm.probation.api.entity.MetricScoreRule;
import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.EvalModeEnum;
import com.epm.probation.api.enums.MetricTypeEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;
import com.epm.probation.api.enums.ScoreModeEnum;
import com.epm.probation.api.vo.MetricCondVO;
import com.epm.probation.api.vo.MetricRuleVO;
import com.epm.probation.api.vo.MetricVO;
import com.epm.probation.biz.domain.ScoreStandardBuilder;
import com.epm.probation.biz.mapper.MetricMapper;
import com.epm.probation.biz.mapper.MetricScoreCondMapper;
import com.epm.probation.biz.mapper.MetricScoreRuleMapper;
import com.epm.probation.biz.service.IMetricCategoryService;
import com.epm.probation.biz.service.IMetricDictService;
import com.epm.probation.biz.service.IMetricService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 指标配置服务实现
 *
 * <p>版本发布是本类最关键的逻辑，固定三步且必须在同一事务内：
 * <ol>
 *   <li>把该 {@code configKey} 的当前版降级（{@code is_current = null}）；</li>
 *   <li>插入新版本行（{@code is_current = 1}，版本号 +1）；</li>
 *   <li>把提交的规则与条件挂到新版本行 id 下。</li>
 * </ol>
 * 漏第 1 步会被唯一键 {@code (config_key, is_current)} 拦住；**漏第 3 步不会报错**，
 * 只会读到没有规则的指标——汇算时全部得 0 分且没有任何异常，所以第 3 步不能拆到别处。
 */
@Service
@AllArgsConstructor
public class MetricServiceImpl extends ServiceImpl<MetricMapper, Metric> implements IMetricService {

    /**
     * {@code config_key} 前缀，与雪花 id 拼成稳定标识；跨版本不变，仅内部与排查使用
     */
    private static final String CONFIG_KEY_PREFIX = "M";

    /**
     * 分类与字典是另外两个聚合，注入服务而不是 Mapper：
     * 分类的唯一性/层级规则、字典的缓存策略都应收在各自服务里
     */
    private final IMetricCategoryService categoryService;

    private final IMetricDictService dictService;

    /**
     * 规则与条件是指标的聚合内部数据，用各自的 Mapper 直接读写
     */
    private final MetricScoreRuleMapper ruleMapper;

    private final MetricScoreCondMapper condMapper;

    @Override
    public IPage<MetricVO> pageList(MetricQuery query) {
        IPage<Metric> pages = page(Page.create(query), Wrappers.<Metric>lambdaQuery()
                // 只查当前版：历史版对用户不可见，列表出现同名多条会让人无法选择
                .eq(Metric::getIsCurrent, IntConst.ONE)
                .eq(ObjUtil.isNotEmpty(query.getCategoryId()), Metric::getCategoryId, query.getCategoryId())
                .eq(query.getMetricType() != null, Metric::getMetricType,
                        query.getMetricType() == null ? null : query.getMetricType().getCode())
                .like(StrUtil.isNotBlank(query.getMetricName()), Metric::getMetricName, query.getMetricName())
                .eq(ObjUtil.isNotEmpty(query.getStatus()), Metric::getStatus, query.getStatus())
                .orderByDesc(Metric::getUpdateTime));

        Map<Long, String> categoryNames = loadCategoryNames(pages.getRecords());
        return pages.convert(item -> toVo(item, categoryNames.get(item.getCategoryId())));
    }

    @Override
    public MetricVO detail(Long id) {
        Metric metric = getById(id);
        if (metric == null) {
            throw new ServiceException("指标不存在或已删除");
        }
        List<MetricScoreRule> rules = ruleMapper.selectList(Wrappers.<MetricScoreRule>lambdaQuery()
                .eq(MetricScoreRule::getMetricId, metric.getId())
                .orderByAsc(MetricScoreRule::getRuleSeq));
        List<MetricScoreCond> conds = loadConds(rules);
        MetricCategory category = categoryService.getById(metric.getCategoryId());

        MetricVO vo = toVo(metric, category == null ? null : category.getCategoryName());
        vo.setRules(toRuleVos(rules, conds, loadDictNames(conds)));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(MetricDTO body) {
        validateRules(body.getRules());
        if (categoryService.getById(body.getCategoryId()) == null) {
            throw new ServiceException("指标分类不存在或已删除");
        }

        String name = body.getMetricName().trim();
        // 计分上限 = 各规则分值的最大值，需求 4.1 明确禁止手工调整
        int scoreCap = body.getRules().stream()
                .mapToInt(MetricRuleDTO::getScore)
                .max()
                .orElse(IntConst.ZERO);

        if (ObjUtil.isEmpty(body.getId())) {
            ensureNameAvailable(name, null);
            Metric metric = new Metric();
            metric.setId(IdWorker.getId());
            metric.setConfigKey(CONFIG_KEY_PREFIX + metric.getId());
            metric.setVersion(IntConst.ONE);
            metric.setIsCurrent(IntConst.ONE);
            metric.setStatus(IntConst.ONE);
            metric.setRefCount(IntConst.ZERO);
            applyFields(metric, body, name, scoreCap);
            save(metric);
            insertRules(metric.getId(), body.getRules());
            return true;
        }

        Metric current = getById(body.getId());
        if (current == null) {
            throw new ServiceException("指标不存在或已删除");
        }
        if (!IntConst.ONE.equals(current.getIsCurrent())) {
            throw new ServiceException("只能编辑当前版本，历史版本不可修改");
        }
        ensureNameAvailable(name, current.getId());

        // 第 1 步：旧版降级。用 configKey 而不是 id，防止历史数据里同一 key 有多个 is_current=1
        update(null, Wrappers.<Metric>lambdaUpdate()
                .set(Metric::getIsCurrent, null)
                .eq(Metric::getConfigKey, current.getConfigKey())
                .eq(Metric::getIsCurrent, IntConst.ONE));

        // 第 2 步：插入新版本行，引用计数归零（模板不会自动升级到新版本）
        Metric next = new Metric();
        next.setId(IdWorker.getId());
        next.setConfigKey(current.getConfigKey());
        next.setVersion(current.getVersion() + IntConst.ONE);
        next.setIsCurrent(IntConst.ONE);
        next.setStatus(current.getStatus());
        next.setRefCount(IntConst.ZERO);
        applyFields(next, body, name, scoreCap);
        save(next);

        // 第 3 步：子表挂到新版本行
        insertRules(next.getId(), body.getRules());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatus(Long id, Integer status) {
        if (!IntConst.ZERO.equals(status) && !IntConst.ONE.equals(status)) {
            throw new ServiceException("指标状态只能是启用或停用");
        }
        Metric metric = getById(id);
        if (metric == null) {
            throw new ServiceException("指标不存在或已删除");
        }
        if (!IntConst.ONE.equals(metric.getIsCurrent())) {
            throw new ServiceException("只能操作当前版本，历史版本不可修改");
        }
        Metric update = new Metric();
        update.setId(id);
        update.setStatus(status);
        return updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        for (Long id : ids) {
            Metric metric = getById(id);
            if (metric == null) {
                continue;
            }
            if (ObjUtil.isNotEmpty(metric.getRefCount()) && metric.getRefCount() > IntConst.ZERO) {
                throw new ServiceException("指标[" + metric.getMetricName() + "]已被模板引用，不能删除");
            }
        }
        // 逻辑删除前把 is_current 置空：否则该行仍占着 (metric_name, is_current) 唯一键，
        // 同名指标再也建不出来，而列表里又看不到它，排查起来毫无线索
        for (Long id : ids) {
            update(null, Wrappers.<Metric>lambdaUpdate()
                    .set(Metric::getIsCurrent, null)
                    .eq(Metric::getId, id));
        }
        return removeByIds(ids);
    }

    /**
     * 校验规则与条件的结构约束
     *
     * <p>数值阈值与文本阈值二选一是跨字段约束，Bean Validation 表达不了，
     * 必须在这里挡住：把「≥」配在文本字段上不会报错，汇算时只会静默得 0 分。
     *
     * <p>不校验 {@code metricCode} 是否存在于口径字典：字典表要等《考核数据口径》
     * 文档导入后才非空（QD-22），在此之前做存在性校验会让所有指标都存不进来。
     *
     * @param rules 规则列表
     */
    private void validateRules(List<MetricRuleDTO> rules) {
        Set<Integer> ruleSeqs = new HashSet<>(rules.size());
        for (MetricRuleDTO rule : rules) {
            if (!ruleSeqs.add(rule.getRuleSeq())) {
                throw new ServiceException("规则序号重复：" + rule.getRuleSeq());
            }
            Set<Integer> condSeqs = new HashSet<>(rule.getConds().size());
            for (MetricCondDTO cond : rule.getConds()) {
                if (!condSeqs.add(cond.getCondSeq())) {
                    throw new ServiceException("条件序号重复：" + cond.getCondSeq());
                }
                CompareOperatorEnum operator = cond.getOperator();
                if (operator.isNumeric() && cond.getThresholdNum() == null) {
                    throw new ServiceException("条件[" + cond.getMetricCode() + "]缺少数值阈值");
                }
                if (!operator.isNumeric() && StrUtil.isBlank(cond.getThresholdText())) {
                    throw new ServiceException("条件[" + cond.getMetricCode() + "]缺少文本条件值");
                }
            }
        }
    }

    /**
     * 校验指标名称在当前版中全局唯一
     *
     * @param name      指标名称
     * @param excludeId 需要排除的当前版行id，新增传 null
     */
    private void ensureNameAvailable(String name, Long excludeId) {
        long count = count(Wrappers.<Metric>lambdaQuery()
                .eq(Metric::getMetricName, name)
                .eq(Metric::getIsCurrent, IntConst.ONE)
                .ne(ObjUtil.isNotEmpty(excludeId), Metric::getId, excludeId));
        if (count > IntConst.ZERO) {
            throw new ServiceException("指标名称[" + name + "]已存在");
        }
    }

    /**
     * 把入参中的可变字段写入实体
     *
     * @param metric   目标实体
     * @param body     入参
     * @param name     已去空的指标名称
     * @param scoreCap 计分上限
     */
    private void applyFields(Metric metric, MetricDTO body, String name, int scoreCap) {
        metric.setCategoryId(body.getCategoryId());
        metric.setMetricType(body.getMetricType().getCode());
        metric.setMetricName(name);
        metric.setMetricDesc(body.getMetricDesc());
        metric.setEvalMode(EvalModeEnum.LOCKED.getCode());
        metric.setScoreMode(ScoreModeEnum.LOCKED.getCode());
        metric.setScoreCap(scoreCap);
        metric.setImprovementSuggestion(body.getImprovementSuggestion());
    }

    /**
     * 写入规则与条件
     *
     * @param metricId 指标版本行id
     * @param rules    规则入参
     */
    private void insertRules(Long metricId, List<MetricRuleDTO> rules) {
        for (MetricRuleDTO ruleDto : rules) {
            MetricScoreRule rule = new MetricScoreRule();
            rule.setId(IdWorker.getId());
            rule.setMetricId(metricId);
            rule.setRuleSeq(ruleDto.getRuleSeq());
            rule.setSatisfyMode(ruleDto.getSatisfyMode().getCode());
            rule.setScore(ruleDto.getScore());
            ruleMapper.insert(rule);

            for (MetricCondDTO condDto : ruleDto.getConds()) {
                MetricScoreCond cond = new MetricScoreCond();
                cond.setId(IdWorker.getId());
                cond.setRuleId(rule.getId());
                cond.setMetricCode(condDto.getMetricCode());
                cond.setOperator(condDto.getOperator().getCode());
                cond.setThresholdNum(condDto.getThresholdNum());
                cond.setThresholdText(condDto.getThresholdText());
                cond.setCondSeq(condDto.getCondSeq());
                condMapper.insert(cond);
            }
        }
    }

    @Override
    public List<MetricScoreRule> listRules(Collection<Long> metricIds) {
        if (metricIds == null || metricIds.isEmpty()) {
            return Collections.emptyList();
        }
        return ruleMapper.selectList(Wrappers.<MetricScoreRule>lambdaQuery()
                .in(MetricScoreRule::getMetricId, metricIds)
                .orderByAsc(MetricScoreRule::getMetricId)
                .orderByAsc(MetricScoreRule::getRuleSeq));
    }

    @Override
    public List<MetricScoreCond> listConds(Collection<Long> ruleIds) {
        if (ruleIds == null || ruleIds.isEmpty()) {
            return Collections.emptyList();
        }
        return condMapper.selectList(Wrappers.<MetricScoreCond>lambdaQuery()
                .in(MetricScoreCond::getRuleId, ruleIds)
                .orderByAsc(MetricScoreCond::getRuleId)
                .orderByAsc(MetricScoreCond::getCondSeq));
    }

    /**
     * 批量加载分类名称，避免列表逐行查库
     *
     * @param metrics 指标列表
     * @return 分类id到名称的映射
     */
    private Map<Long, String> loadCategoryNames(List<Metric> metrics) {
        Set<Long> categoryIds = metrics.stream()
                .map(Metric::getCategoryId)
                .filter(ObjUtil::isNotEmpty)
                .collect(Collectors.toSet());
        if (categoryIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return categoryService.listByIds(categoryIds).stream()
                .collect(Collectors.toMap(MetricCategory::getId, MetricCategory::getCategoryName));
    }

    /**
     * 按规则批量加载条件
     *
     * @param rules 规则列表
     * @return 条件列表，按规则、条件序号升序
     */
    private List<MetricScoreCond> loadConds(List<MetricScoreRule> rules) {
        if (rules.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ruleIds = rules.stream().map(MetricScoreRule::getId).toList();
        return condMapper.selectList(Wrappers.<MetricScoreCond>lambdaQuery()
                .in(MetricScoreCond::getRuleId, ruleIds)
                .orderByAsc(MetricScoreCond::getRuleId)
                .orderByAsc(MetricScoreCond::getCondSeq));
    }

    /**
     * 加载考核数据名称
     *
     * <p>字典未导入时返回空映射，展示层回退为编码——不能因为字典空就拒绝保存指标。
     *
     * @param conds 条件列表
     * @return 编码到名称的映射
     */
    private Map<String, String> loadDictNames(List<MetricScoreCond> conds) {
        Set<String> codes = conds.stream()
                .map(MetricScoreCond::getMetricCode)
                .collect(Collectors.toSet());
        if (codes.isEmpty()) {
            return Collections.emptyMap();
        }
        return dictService.nameMap(codes);
    }

    /**
     * 实体转列表项
     *
     * @param metric       指标实体
     * @param categoryName 分类名称
     * @return 列表项
     */
    private MetricVO toVo(Metric metric, String categoryName) {
        MetricVO vo = new MetricVO();
        vo.setId(metric.getId());
        vo.setConfigKey(metric.getConfigKey());
        vo.setVersion(metric.getVersion());
        vo.setCategoryId(metric.getCategoryId());
        vo.setCategoryName(categoryName);
        MetricTypeEnum type = MetricTypeEnum.of(metric.getMetricType());
        vo.setMetricType(type);
        vo.setMetricTypeName(type == null ? null : type.getDesc());
        vo.setMetricName(metric.getMetricName());
        vo.setMetricDesc(metric.getMetricDesc());
        vo.setImprovementSuggestion(metric.getImprovementSuggestion());
        vo.setScoreCap(metric.getScoreCap());
        vo.setStatus(metric.getStatus());
        vo.setRefCount(metric.getRefCount());
        vo.setUpdateTime(metric.getUpdateTime());
        return vo;
    }

    /**
     * 组装规则与条件，并生成评分标准文案
     *
     * @param rules      规则列表
     * @param conds      条件列表
     * @param dictNames  考核数据名称映射
     * @return 规则列表
     */
    private List<MetricRuleVO> toRuleVos(List<MetricScoreRule> rules, List<MetricScoreCond> conds,
                                         Map<String, String> dictNames) {
        Map<Long, List<MetricScoreCond>> condsByRule = conds.stream()
                .collect(Collectors.groupingBy(MetricScoreCond::getRuleId));
        List<MetricRuleVO> result = new ArrayList<>(rules.size());
        for (MetricScoreRule rule : rules) {
            List<MetricScoreCond> ruleConds = condsByRule.getOrDefault(rule.getId(), Collections.emptyList());
            List<MetricCondVO> condVos = ruleConds.stream()
                    .map(cond -> toCondVo(cond, dictNames))
                    .toList();
            SatisfyModeEnum mode = SatisfyModeEnum.of(rule.getSatisfyMode());

            MetricRuleVO vo = new MetricRuleVO();
            vo.setRuleSeq(rule.getRuleSeq());
            vo.setSatisfyMode(mode);
            vo.setSatisfyModeName(mode == null ? null : mode.getDesc());
            vo.setScore(rule.getScore());
            vo.setConds(condVos);
            vo.setStandardText(ScoreStandardBuilder.build(rule.getScore(), mode,
                    ruleConds.stream().map(cond -> toCondition(cond, dictNames)).toList()));
            result.add(vo);
        }
        return result;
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
     * 条件实体转文案片段
     *
     * <p>文案里的名称与条件列表保持同一来源（字典名，缺失时回退编码），
     * 否则同一页面上「条件」和「评分标准」会显示成两个不同的叫法。
     *
     * @param cond      条件实体
     * @param dictNames 考核数据名称映射
     * @return 文案片段
     */
    private ScoreStandardBuilder.Condition toCondition(MetricScoreCond cond, Map<String, String> dictNames) {
        return new ScoreStandardBuilder.Condition(
                dictNames.getOrDefault(cond.getMetricCode(), cond.getMetricCode()),
                CompareOperatorEnum.of(cond.getOperator()),
                cond.getThresholdNum(), cond.getThresholdText());
    }
}
