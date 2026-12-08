package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.JsonUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.common.jdbc.provider.Page;
import com.epm.probation.api.constant.MetricCodeConst;
import com.epm.probation.api.dto.SchemeDTO;
import com.epm.probation.api.dto.SchemeMatchCandidate;
import com.epm.probation.api.dto.SchemeNodeTimeDTO;
import com.epm.probation.api.dto.SchemeScopeDTO;
import com.epm.probation.api.dto.SchemeStandardCondDTO;
import com.epm.probation.api.dto.SchemeStandardDTO;
import com.epm.probation.api.dto.SchemeValueMapDTO;
import com.epm.probation.api.dto.query.SchemeQuery;
import com.epm.probation.api.entity.Scheme;
import com.epm.probation.api.entity.SchemeNodeTime;
import com.epm.probation.api.entity.SchemeScope;
import com.epm.probation.api.entity.SchemeStandard;
import com.epm.probation.api.entity.SchemeStandardCond;
import com.epm.probation.api.entity.SchemeValueMap;
import com.epm.probation.api.entity.Template;
import com.epm.probation.api.enums.AdminTypeEnum;
import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.DeptCategoryEnum;
import com.epm.probation.api.enums.NavigatorModeEnum;
import com.epm.probation.api.enums.NavigatorTypeEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.enums.ScopeTypeEnum;
import com.epm.probation.api.enums.TraineeTypeEnum;
import com.epm.probation.api.vo.SchemeNodeTimeVO;
import com.epm.probation.api.vo.SchemeScopeVO;
import com.epm.probation.api.vo.SchemeStandardCondVO;
import com.epm.probation.api.vo.SchemeStandardVO;
import com.epm.probation.api.vo.SchemeVO;
import com.epm.probation.api.vo.SchemeValueMapVO;
import com.epm.probation.biz.domain.ConfigCodeGenerator;
import com.epm.probation.biz.domain.SchemeRuleChecker;
import com.epm.probation.biz.domain.StandardTextBuilder;
import com.epm.probation.biz.mapper.SchemeMapper;
import com.epm.probation.biz.mapper.SchemeNodeTimeMapper;
import com.epm.probation.biz.mapper.SchemeScopeMapper;
import com.epm.probation.biz.mapper.SchemeStandardCondMapper;
import com.epm.probation.biz.mapper.SchemeStandardMapper;
import com.epm.probation.biz.mapper.SchemeValueMapMapper;
import com.epm.probation.biz.service.IBaseFieldService;
import com.epm.probation.biz.service.IMetricDictService;
import com.epm.probation.biz.service.ISchemeService;
import com.epm.probation.biz.service.ITemplateService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
 * 试用期方案服务实现
 *
 * <p>方案是配置层聚合根，发布新版本要复制 5 张子表，固定三步且同事务：
 * 旧版降级 → 插新版 → 子表挂新版本行。**漏第三步不会报错**，方案能读出来但
 * 没有适用人群与标准，员工匹配时全部落空，直到批量任务跑出「方案匹配异常」才暴露。
 */
@Service
@AllArgsConstructor
public class SchemeServiceImpl extends ServiceImpl<SchemeMapper, Scheme> implements ISchemeService {

    /**
     * 方案编码前缀，形如 {@code FA202611210001}
     */
    private static final String SCHEME_CODE_PREFIX = "FA";

    /**
     * 入职日期基准
     */
    private static final int OFFSET_BASE_ENTRY = 1;

    /**
     * 预计转正日期基准
     */
    private static final int OFFSET_BASE_REGULAR = 2;

    /**
     * 模板与基座字段属于其他聚合，注入服务；5 张子表是本聚合内部数据，用 Mapper
     */
    private final ITemplateService templateService;

    private final IBaseFieldService baseFieldService;

    private final IMetricDictService dictService;

    private final SchemeScopeMapper scopeMapper;

    private final SchemeNodeTimeMapper nodeTimeMapper;

    private final SchemeStandardMapper standardMapper;

    private final SchemeStandardCondMapper standardCondMapper;

    private final SchemeValueMapMapper valueMapMapper;

    @Override
    public IPage<SchemeVO> pageList(SchemeQuery query) {
        IPage<Scheme> pages = page(Page.create(query), Wrappers.<Scheme>lambdaQuery()
                // 只查当前版：历史版对用户不可见
                .eq(Scheme::getIsCurrent, IntConst.ONE)
                .like(StrUtil.isNotBlank(query.getSchemeName()), Scheme::getSchemeName, query.getSchemeName())
                .eq(query.getSchemeType() != null, Scheme::getSchemeType,
                        query.getSchemeType() == null ? null : query.getSchemeType().getCode())
                .eq(ObjUtil.isNotEmpty(query.getStatus()), Scheme::getStatus, query.getStatus())
                // 列表顺序与匹配顺序一致：优先级高的在前，同优先级按最近更新
                .orderByDesc(Scheme::getPriority)
                .orderByDesc(Scheme::getUpdateTime));
        return pages.convert(this::toVo);
    }

    @Override
    public List<SchemeMatchCandidate> listMatchCandidates(SchemeTypeEnum schemeType) {
        if (schemeType == null) {
            return List.of();
        }
        // 匹配顺序按需求 4.3.6：优先级降序，同优先级按创建时间倒序（不是更新时间）
        List<Scheme> schemes = list(Wrappers.<Scheme>lambdaQuery()
                .eq(Scheme::getSchemeType, schemeType.getCode())
                .eq(Scheme::getStatus, IntConst.ONE)
                .orderByDesc(Scheme::getPriority)
                .orderByDesc(Scheme::getCreateTime));
        if (schemes.isEmpty()) {
            return List.of();
        }
        List<Long> schemeIds = schemes.stream().map(Scheme::getId).toList();
        Map<Long, List<SchemeScope>> scopeMap = scopeMapper.selectList(Wrappers.<SchemeScope>lambdaQuery()
                        .in(SchemeScope::getSchemeId, schemeIds))
                .stream()
                .collect(Collectors.groupingBy(SchemeScope::getSchemeId));
        List<SchemeMatchCandidate> result = new ArrayList<>(schemes.size());
        for (Scheme scheme : schemes) {
            SchemeMatchCandidate candidate = new SchemeMatchCandidate();
            candidate.setSchemeId(scheme.getId());
            candidate.setConfigKey(scheme.getConfigKey());
            candidate.setVersion(scheme.getVersion());
            candidate.setSchemeType(schemeType);
            candidate.setPriority(scheme.getPriority());
            candidate.setCreateTime(scheme.getCreateTime());
            candidate.setScopes(toScopeVos(scopeMap.getOrDefault(scheme.getId(), List.of())));
            result.add(candidate);
        }
        return result;
    }

    /**
     * 适用人群实体转 VO
     *
     * <p>匹配只比取值，不解析名称：批量候选若逐个查字典与组织树，N 个方案就是 N 次多余查询。
     *
     * @param scopes 条件实体
     * @return 条件 VO
     */
    private List<SchemeScopeVO> toScopeVos(List<SchemeScope> scopes) {
        List<SchemeScopeVO> result = new ArrayList<>(scopes.size());
        for (SchemeScope scope : scopes) {
            SchemeScopeVO vo = new SchemeScopeVO();
            vo.setScopeType(ScopeTypeEnum.of(scope.getScopeType()));
            vo.setValues(parseValues(scope.getScopeValues()));
            result.add(vo);
        }
        return result;
    }

    @Override
    public SchemeVO detail(Long id) {
        Scheme scheme = getById(id);
        if (scheme == null) {
            throw new ServiceException("方案不存在或已删除");
        }
        SchemeVO vo = toVo(scheme);
        vo.setScopes(loadScopes(scheme.getId()));
        vo.setNodeTimes(loadNodeTimes(scheme.getId()));
        vo.setStandards(loadStandards(scheme.getId()));
        vo.setValueMaps(loadValueMaps(scheme.getId()));
        if (ObjUtil.isNotEmpty(scheme.getTemplateId())) {
            Template template = templateService.getById(scheme.getTemplateId());
            vo.setTemplateName(template == null ? null : template.getTemplateName());
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(SchemeDTO body) {
        normalize(body);

        Map<String, String> baseFieldNames = baseFieldService.enabledNameMap();
        List<String> errors = new ArrayList<>(SchemeRuleChecker.check(body, baseFieldNames));
        Template template = checkTemplate(body, errors);
        if (!errors.isEmpty()) {
            throw new ServiceException(String.join("；", errors));
        }

        Scheme current = null;
        if (ObjUtil.isNotEmpty(body.getId())) {
            current = getById(body.getId());
            if (current == null) {
                throw new ServiceException("方案不存在或已删除");
            }
            if (!IntConst.ONE.equals(current.getIsCurrent())) {
                throw new ServiceException("只能编辑当前版本，历史版本不可修改");
            }
        }

        Map<String, String> dictNames = loadMetricNames(body);
        if (current == null) {
            String code = ConfigCodeGenerator.generate(SCHEME_CODE_PREFIX);
            Scheme entity = new Scheme();
            entity.setId(IdWorker.getId());
            // 新建时 configKey 与展示编码相同，后续版本只保留 configKey
            entity.setConfigKey(code);
            entity.setSchemeCode(code);
            entity.setVersion(IntConst.ONE);
            entity.setIsCurrent(IntConst.ONE);
            entity.setStatus(IntConst.ONE);
            entity.setRefCount(IntConst.ZERO);
            applyFields(entity, body, template);
            save(entity);
            insertChildren(entity.getId(), body, dictNames, baseFieldNames);
            return true;
        }

        // 第 1 步：旧版降级。按 configKey 而不是 id，防止历史数据里同一 key 有多个当前版
        update(null, Wrappers.<Scheme>lambdaUpdate()
                .set(Scheme::getIsCurrent, null)
                .eq(Scheme::getConfigKey, current.getConfigKey())
                .eq(Scheme::getIsCurrent, IntConst.ONE));

        // 第 2 步：插入新版本行。引用计数归零——已匹配员工仍钉着旧版本
        Scheme next = new Scheme();
        next.setId(IdWorker.getId());
        next.setConfigKey(current.getConfigKey());
        next.setSchemeCode(current.getSchemeCode());
        next.setVersion(current.getVersion() + IntConst.ONE);
        next.setIsCurrent(IntConst.ONE);
        next.setStatus(current.getStatus());
        next.setRefCount(IntConst.ZERO);
        applyFields(next, body, template);
        save(next);

        // 第 3 步：5 张子表挂到新版本行
        insertChildren(next.getId(), body, dictNames, baseFieldNames);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatus(Long id, Integer status) {
        if (!IntConst.ZERO.equals(status) && !IntConst.ONE.equals(status)) {
            throw new ServiceException("方案状态只能是启用或停用");
        }
        Scheme scheme = getById(id);
        if (scheme == null) {
            throw new ServiceException("方案不存在或已删除");
        }
        if (!IntConst.ONE.equals(scheme.getIsCurrent())) {
            throw new ServiceException("只能操作当前版本，历史版本不可修改");
        }
        Scheme update = new Scheme();
        update.setId(id);
        update.setStatus(status);
        return updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        for (Long id : ids) {
            Scheme scheme = getById(id);
            if (scheme == null) {
                continue;
            }
            // 引用计数按版本统计：发过新版本后当前版 refCount=0，旧版本可能仍被员工钉着
            long referenced = count(Wrappers.<Scheme>lambdaQuery()
                    .eq(Scheme::getConfigKey, scheme.getConfigKey())
                    .gt(Scheme::getRefCount, IntConst.ZERO));
            if (referenced > IntConst.ZERO) {
                throw new ServiceException("方案[" + scheme.getSchemeName() + "]已被员工引用，不能删除");
            }
        }
        // 逻辑删除前把 is_current 置空，释放唯一键 (config_key, is_current)
        for (Long id : ids) {
            update(null, Wrappers.<Scheme>lambdaUpdate()
                    .set(Scheme::getIsCurrent, null)
                    .eq(Scheme::getId, id));
        }
        return removeByIds(ids);
    }

    /**
     * 归一化互斥字段
     *
     * <p>前端切换类型或分配方式时往往保留旧值，这里统一清掉，避免落库出现
     * 「试用期转正方案却带着考核期月数」这类自相矛盾的数据。
     *
     * @param body 方案入参
     */
    private void normalize(SchemeDTO body) {
        if (body.getAssessEnabled() == null) {
            body.setAssessEnabled(IntConst.ZERO);
        }
        if (body.getAiEvalEnabled() == null) {
            body.setAiEvalEnabled(IntConst.ZERO);
        }
        // 开启 AI 评价要求评估事项可用，否则 AI 没有任何输入【需求 4.3.5(2)】
        if (IntConst.ONE.equals(body.getAiEvalEnabled())) {
            body.setAssessEnabled(IntConst.ONE);
        }
        if (SchemeTypeEnum.PROBATION == body.getSchemeType()) {
            body.setPassMonths(null);
        }
        if (NavigatorTypeEnum.SPECIFIED != body.getNavigatorType()) {
            body.setNavigatorId(null);
            body.setNavigatorName(null);
        }
    }

    /**
     * 校验评估模板
     *
     * @param body   方案入参
     * @param errors 错误收集器
     * @return 模板实体；未启用评估时返回 null
     */
    private Template checkTemplate(SchemeDTO body, List<String> errors) {
        if (!IntConst.ONE.equals(body.getAssessEnabled())) {
            return null;
        }
        if (body.getTemplateId() == null) {
            errors.add("启用试用期评估后必须选择评估模板");
            return null;
        }
        Template template = templateService.getById(body.getTemplateId());
        if (template == null) {
            errors.add("评估模板不存在或已删除");
            return null;
        }
        if (!IntConst.ONE.equals(template.getIsCurrent())) {
            errors.add("只能选择当前版本的评估模板");
            return null;
        }
        if (!IntConst.ONE.equals(template.getStatus())) {
            errors.add("只能选择启用状态的评估模板");
            return null;
        }
        return template;
    }

    /**
     * 写入 5 张子表
     *
     * @param schemeId       方案版本行id
     * @param body           方案入参
     * @param dictNames      考核数据名称映射
     * @param baseFieldNames 基座字段映射
     */
    private void insertChildren(Long schemeId, SchemeDTO body,
                                Map<String, String> dictNames, Map<String, String> baseFieldNames) {
        insertScopes(schemeId, body.getScopes());
        insertNodeTimes(schemeId, body.getNodeTimes());
        insertStandards(schemeId, body.getStandards(), dictNames);
        insertValueMaps(schemeId, body.getValueMaps(), dictNames, baseFieldNames);
    }

    /**
     * 写入适用人群
     *
     * <p>同一条件类型出现多次时按顺序合并取值：一个维度落一行，
     * 读取与匹配都不必处理「同类型多行」。
     *
     * @param schemeId 方案版本行id
     * @param scopes   条件入参
     */
    private void insertScopes(Long schemeId, List<SchemeScopeDTO> scopes) {
        if (scopes == null || scopes.isEmpty()) {
            return;
        }
        Map<ScopeTypeEnum, LinkedHashSet<String>> merged = new LinkedHashMap<>();
        for (SchemeScopeDTO dto : scopes) {
            merged.computeIfAbsent(dto.getScopeType(), key -> new LinkedHashSet<>()).addAll(dto.getValues());
        }
        merged.forEach((type, values) -> {
            SchemeScope entity = new SchemeScope();
            entity.setId(IdWorker.getId());
            entity.setSchemeId(schemeId);
            entity.setScopeType(type.getCode());
            entity.setScopeValues(JsonUtil.toJson(values));
            scopeMapper.insert(entity);
        });
    }

    /**
     * 写入节点时间
     *
     * @param schemeId  方案版本行id
     * @param nodeTimes 节点时间入参
     */
    private void insertNodeTimes(Long schemeId, List<SchemeNodeTimeDTO> nodeTimes) {
        if (nodeTimes == null || nodeTimes.isEmpty()) {
            return;
        }
        for (SchemeNodeTimeDTO dto : nodeTimes) {
            SchemeNodeTime entity = new SchemeNodeTime();
            entity.setId(IdWorker.getId());
            entity.setSchemeId(schemeId);
            entity.setNodeType(dto.getNodeType().getCode());
            entity.setOffsetBase(NodeTypeEnum.TARGET_CONFIRM == dto.getNodeType()
                    ? OFFSET_BASE_ENTRY : OFFSET_BASE_REGULAR);
            entity.setStartOffset(dto.getStartOffset());
            entity.setEndOffset(dto.getEndOffset());
            entity.setRemindEnabled(dto.getRemindEnabled() == null ? IntConst.ONE : dto.getRemindEnabled());
            nodeTimeMapper.insert(entity);
        }
    }

    /**
     * 写入转正标准与条件
     *
     * @param schemeId  方案版本行id
     * @param standards 标准入参
     * @param dictNames 考核数据名称映射
     */
    private void insertStandards(Long schemeId, List<SchemeStandardDTO> standards, Map<String, String> dictNames) {
        if (standards == null || standards.isEmpty()) {
            return;
        }
        for (SchemeStandardDTO dto : standards) {
            SchemeStandard standard = new SchemeStandard();
            standard.setId(IdWorker.getId());
            standard.setSchemeId(schemeId);
            standard.setSeqNo(dto.getSeqNo());
            standard.setSatisfyMode(dto.getSatisfyMode().getCode());
            standard.setStandardText(StandardTextBuilder.build(dto.getSeqNo(), dto.getSatisfyMode(),
                    dto.getConds().stream().map(cond -> toCondition(cond, dictNames)).toList()));
            standardMapper.insert(standard);

            for (SchemeStandardCondDTO condDto : dto.getConds()) {
                SchemeStandardCond cond = new SchemeStandardCond();
                cond.setId(IdWorker.getId());
                cond.setStandardId(standard.getId());
                cond.setMetricCode(condDto.getMetricCode());
                cond.setOperator(condDto.getOperator().getCode());
                cond.setThresholdNum(condDto.getThresholdNum());
                cond.setThresholdText(condDto.getThresholdText());
                cond.setCondSeq(condDto.getCondSeq());
                standardCondMapper.insert(cond);
            }
        }
    }

    /**
     * 写入流程传值映射
     *
     * @param schemeId       方案版本行id
     * @param valueMaps      映射入参
     * @param dictNames      考核数据名称映射
     * @param baseFieldNames 基座字段映射
     */
    private void insertValueMaps(Long schemeId, List<SchemeValueMapDTO> valueMaps,
                                 Map<String, String> dictNames, Map<String, String> baseFieldNames) {
        if (valueMaps == null || valueMaps.isEmpty()) {
            return;
        }
        int index = 0;
        for (SchemeValueMapDTO dto : valueMaps) {
            SchemeValueMap entity = new SchemeValueMap();
            entity.setId(IdWorker.getId());
            entity.setSchemeId(schemeId);
            entity.setMetricCode(dto.getMetricCode());
            entity.setBaseFieldKey(dto.getBaseFieldKey());
            // 名称以字典为准：前端传来的可能是旧名称，落库后列表会与下拉不一致
            entity.setBaseFieldName(baseFieldNames.getOrDefault(dto.getBaseFieldKey(),
                    StrUtil.isNotBlank(dto.getBaseFieldName()) ? dto.getBaseFieldName() : dto.getBaseFieldKey()));
            entity.setSortNo(dto.getSortNo() == null ? index : dto.getSortNo());
            valueMapMapper.insert(entity);
            index++;
        }
    }

    /**
     * 条件入参转文案片段
     *
     * @param cond      条件入参
     * @param dictNames 考核数据名称映射
     * @return 文案片段
     */
    private StandardTextBuilder.Condition toCondition(SchemeStandardCondDTO cond, Map<String, String> dictNames) {
        return new StandardTextBuilder.Condition(displayName(cond.getMetricCode(), dictNames),
                cond.getOperator(), cond.getThresholdNum(), cond.getThresholdText());
    }

    /**
     * 加载方案中用到的考核数据名称
     *
     * @param body 方案入参
     * @return 编码到名称
     */
    private Map<String, String> loadMetricNames(SchemeDTO body) {
        Set<String> codes = new LinkedHashSet<>();
        if (body.getStandards() != null) {
            body.getStandards().stream()
                    .filter(item -> item.getConds() != null)
                    .flatMap(item -> item.getConds().stream())
                    .map(SchemeStandardCondDTO::getMetricCode)
                    .forEach(codes::add);
        }
        if (body.getValueMaps() != null) {
            body.getValueMaps().stream().map(SchemeValueMapDTO::getMetricCode).forEach(codes::add);
        }
        return dictService.nameMap(codes);
    }

    /**
     * 展示名称：内部生成的「试用期评估得分」不在口径字典里，单独兜底
     *
     * @param metricCode 编码
     * @param dictNames  字典映射
     * @return 名称，字典缺失时返回编码
     */
    private String displayName(String metricCode, Map<String, String> dictNames) {
        if (MetricCodeConst.ASSESS_SCORE.equals(metricCode)) {
            return MetricCodeConst.ASSESS_SCORE_NAME;
        }
        return dictNames.getOrDefault(metricCode, metricCode);
    }

    /**
     * 把入参中的可变字段写入实体
     *
     * @param scheme   目标实体
     * @param body     入参
     * @param template 已校验的模板，可能为 null
     */
    private void applyFields(Scheme scheme, SchemeDTO body, Template template) {
        scheme.setSchemeName(body.getSchemeName().trim());
        scheme.setDescription(body.getDescription());
        scheme.setSchemeType(body.getSchemeType().getCode());
        scheme.setPriority(body.getPriority());
        scheme.setApplyDays(body.getApplyDays());
        scheme.setPassMonths(body.getPassMonths());
        scheme.setNavigatorMode(body.getNavigatorMode().getCode());
        scheme.setNavigatorType(body.getNavigatorType().getCode());
        scheme.setNavigatorId(body.getNavigatorId());
        scheme.setNavigatorName(body.getNavigatorName());
        scheme.setAssessEnabled(body.getAssessEnabled());
        // 未启用评估时保留模板 id，方便再次启用时回显隐藏前的配置
        scheme.setTemplateId(template == null ? body.getTemplateId() : template.getId());
        scheme.setAiEvalEnabled(body.getAiEvalEnabled());
    }

    /**
     * 加载适用人群
     *
     * @param schemeId 方案版本行id
     * @return 条件列表
     */
    private List<SchemeScopeVO> loadScopes(Long schemeId) {
        List<SchemeScope> scopes = scopeMapper.selectList(Wrappers.<SchemeScope>lambdaQuery()
                .eq(SchemeScope::getSchemeId, schemeId)
                .orderByAsc(SchemeScope::getId));
        List<SchemeScopeVO> result = new ArrayList<>(scopes.size());
        for (SchemeScope scope : scopes) {
            ScopeTypeEnum type = ScopeTypeEnum.of(scope.getScopeType());
            List<String> values = parseValues(scope.getScopeValues());
            SchemeScopeVO vo = new SchemeScopeVO();
            vo.setScopeType(type);
            vo.setScopeTypeName(type == null ? null : type.getDesc());
            vo.setValues(values);
            vo.setValueNames(resolveValueNames(type, values));
            result.add(vo);
        }
        return result;
    }

    /**
     * 加载节点时间
     *
     * @param schemeId 方案版本行id
     * @return 节点时间列表
     */
    private List<SchemeNodeTimeVO> loadNodeTimes(Long schemeId) {
        List<SchemeNodeTime> nodes = nodeTimeMapper.selectList(Wrappers.<SchemeNodeTime>lambdaQuery()
                .eq(SchemeNodeTime::getSchemeId, schemeId)
                .orderByAsc(SchemeNodeTime::getNodeType));
        List<SchemeNodeTimeVO> result = new ArrayList<>(nodes.size());
        for (SchemeNodeTime node : nodes) {
            NodeTypeEnum type = NodeTypeEnum.of(node.getNodeType());
            SchemeNodeTimeVO vo = new SchemeNodeTimeVO();
            vo.setNodeType(type);
            vo.setNodeTypeName(type == null ? null : type.getDesc());
            vo.setOffsetBase(node.getOffsetBase());
            vo.setStartOffset(node.getStartOffset());
            vo.setEndOffset(node.getEndOffset());
            vo.setRemindEnabled(node.getRemindEnabled());
            result.add(vo);
        }
        return result;
    }

    /**
     * 加载转正标准
     *
     * @param schemeId 方案版本行id
     * @return 标准列表
     */
    private List<SchemeStandardVO> loadStandards(Long schemeId) {
        List<SchemeStandard> standards = standardMapper.selectList(Wrappers.<SchemeStandard>lambdaQuery()
                .eq(SchemeStandard::getSchemeId, schemeId)
                .orderByAsc(SchemeStandard::getSeqNo));
        if (standards.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> standardIds = standards.stream().map(SchemeStandard::getId).toList();
        Map<Long, List<SchemeStandardCond>> condsByStandard = standardCondMapper.selectList(
                        Wrappers.<SchemeStandardCond>lambdaQuery()
                                .in(SchemeStandardCond::getStandardId, standardIds)
                                .orderByAsc(SchemeStandardCond::getCondSeq))
                .stream()
                .collect(Collectors.groupingBy(SchemeStandardCond::getStandardId, LinkedHashMap::new, Collectors.toList()));
        Map<String, String> dictNames = dictService.nameMap(collectMetricCodes(condsByStandard));

        List<SchemeStandardVO> result = new ArrayList<>(standards.size());
        for (SchemeStandard standard : standards) {
            SatisfyModeEnum mode = SatisfyModeEnum.of(standard.getSatisfyMode());
            List<SchemeStandardCond> conds = condsByStandard.getOrDefault(standard.getId(), Collections.emptyList());

            SchemeStandardVO vo = new SchemeStandardVO();
            vo.setId(standard.getId());
            vo.setSeqNo(standard.getSeqNo());
            vo.setSatisfyMode(mode);
            vo.setSatisfyModeName(mode == null ? null : mode.getDesc());
            vo.setStandardText(standard.getStandardText());
            vo.setConds(conds.stream().map(cond -> toCondVo(cond, dictNames)).toList());
            result.add(vo);
        }
        return result;
    }

    /**
     * 加载流程传值映射
     *
     * @param schemeId 方案版本行id
     * @return 映射列表
     */
    private List<SchemeValueMapVO> loadValueMaps(Long schemeId) {
        List<SchemeValueMap> maps = valueMapMapper.selectList(Wrappers.<SchemeValueMap>lambdaQuery()
                .eq(SchemeValueMap::getSchemeId, schemeId)
                .orderByAsc(SchemeValueMap::getSortNo));
        if (maps.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, String> dictNames = dictService.nameMap(
                maps.stream().map(SchemeValueMap::getMetricCode).collect(Collectors.toSet()));
        List<SchemeValueMapVO> result = new ArrayList<>(maps.size());
        for (SchemeValueMap map : maps) {
            SchemeValueMapVO vo = new SchemeValueMapVO();
            vo.setMetricCode(map.getMetricCode());
            vo.setMetricName(displayName(map.getMetricCode(), dictNames));
            vo.setBaseFieldKey(map.getBaseFieldKey());
            vo.setBaseFieldName(map.getBaseFieldName());
            vo.setSortNo(map.getSortNo());
            result.add(vo);
        }
        return result;
    }

    /**
     * 收集条件里的考核数据编码
     *
     * @param condsByStandard 标准id到条件的映射
     * @return 编码集合
     */
    private Set<String> collectMetricCodes(Map<Long, List<SchemeStandardCond>> condsByStandard) {
        return condsByStandard.values().stream()
                .flatMap(List::stream)
                .map(SchemeStandardCond::getMetricCode)
                .collect(Collectors.toSet());
    }

    /**
     * 条件实体转展示对象
     *
     * @param cond      条件实体
     * @param dictNames 考核数据名称映射
     * @return 条件展示对象
     */
    private SchemeStandardCondVO toCondVo(SchemeStandardCond cond, Map<String, String> dictNames) {
        CompareOperatorEnum operator = CompareOperatorEnum.of(cond.getOperator());
        SchemeStandardCondVO vo = new SchemeStandardCondVO();
        vo.setCondSeq(cond.getCondSeq());
        vo.setMetricCode(cond.getMetricCode());
        vo.setMetricName(displayName(cond.getMetricCode(), dictNames));
        vo.setOperator(operator);
        vo.setOperatorSymbol(operator == null ? null : operator.getSymbol());
        vo.setThresholdNum(cond.getThresholdNum());
        vo.setThresholdText(cond.getThresholdText());
        return vo;
    }

    /**
     * 解析取值 JSON
     *
     * @param json JSON 数组文本
     * @return 取值列表；解析失败返回空列表，不让单行脏数据打不开整张详情
     */
    private List<String> parseValues(String json) {
        if (StrUtil.isBlank(json)) {
            return Collections.emptyList();
        }
        String[] values = JsonUtil.toBean(json, String[].class);
        return values == null ? Collections.emptyList() : List.of(values);
    }

    /**
     * 解析取值名称
     *
     * <p>部门与岗位只在业务 id 层面存储，名称由前端用已加载的组织树/岗位表渲染；
     * 类别与职等是枚举，服务端直接给出中文与 L1~L14。
     *
     * @param type   条件类型
     * @param values 取值
     * @return 名称列表；部门/岗位返回空列表
     */
    private List<String> resolveValueNames(ScopeTypeEnum type, List<String> values) {
        if (type == null || type == ScopeTypeEnum.DEPT || type == ScopeTypeEnum.EXCLUDE_DEPT
                || type == ScopeTypeEnum.POST) {
            return Collections.emptyList();
        }
        return values.stream()
                .map(value -> resolveValueName(type, value))
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * 解析单个取值名称
     *
     * @param type  条件类型
     * @param value 取值
     * @return 名称；无法识别返回 null
     */
    private String resolveValueName(ScopeTypeEnum type, String value) {
        Integer code = parseInt(value);
        if (code == null) {
            return null;
        }
        return switch (type) {
            case DEPT_CATEGORY -> {
                DeptCategoryEnum item = DeptCategoryEnum.of(code);
                yield item == null ? null : item.getDesc();
            }
            case JOB_LEVEL -> "L" + code;
            case ADMIN_TYPE -> {
                AdminTypeEnum item = AdminTypeEnum.of(code);
                yield item == null ? null : item.getDesc();
            }
            case TRAINEE_TYPE -> {
                TraineeTypeEnum item = TraineeTypeEnum.of(code);
                yield item == null ? null : item.getDesc();
            }
            default -> null;
        };
    }

    /**
     * 安全解析整数
     *
     * @param value 文本
     * @return 整数；非法返回 null
     */
    private Integer parseInt(String value) {
        try {
            return Integer.valueOf(value.trim());
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * 实体转列表项
     *
     * @param scheme 方案实体
     * @return 列表项
     */
    private SchemeVO toVo(Scheme scheme) {
        SchemeTypeEnum type = SchemeTypeEnum.of(scheme.getSchemeType());
        NavigatorModeEnum mode = NavigatorModeEnum.of(scheme.getNavigatorMode());
        NavigatorTypeEnum navigatorType = NavigatorTypeEnum.of(scheme.getNavigatorType());

        SchemeVO vo = new SchemeVO();
        vo.setId(scheme.getId());
        vo.setConfigKey(scheme.getConfigKey());
        vo.setVersion(scheme.getVersion());
        vo.setSchemeCode(scheme.getSchemeCode());
        vo.setSchemeName(scheme.getSchemeName());
        vo.setDescription(scheme.getDescription());
        vo.setSchemeType(type);
        vo.setSchemeTypeName(type == null ? null : type.getDesc());
        vo.setPriority(scheme.getPriority());
        vo.setStatus(scheme.getStatus());
        vo.setApplyDays(scheme.getApplyDays());
        vo.setPassMonths(scheme.getPassMonths());
        vo.setNavigatorMode(mode);
        vo.setNavigatorModeName(mode == null ? null : mode.getDesc());
        vo.setNavigatorType(navigatorType);
        vo.setNavigatorTypeName(navigatorType == null ? null : navigatorType.getDesc());
        vo.setNavigatorId(scheme.getNavigatorId());
        vo.setNavigatorName(scheme.getNavigatorName());
        vo.setAssessEnabled(scheme.getAssessEnabled());
        vo.setTemplateId(scheme.getTemplateId());
        vo.setAiEvalEnabled(scheme.getAiEvalEnabled());
        vo.setRefCount(scheme.getRefCount());
        vo.setUpdateTime(scheme.getUpdateTime());
        return vo;
    }
}
