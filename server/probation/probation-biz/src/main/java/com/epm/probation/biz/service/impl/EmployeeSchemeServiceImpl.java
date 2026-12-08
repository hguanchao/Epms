package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.SchemeMatchCandidate;
import com.epm.probation.api.dto.adjust.PostponePlan;
import com.epm.probation.api.entity.EmpConfigRef;
import com.epm.probation.api.entity.EmpItem;
import com.epm.probation.api.entity.EmpKeyMetric;
import com.epm.probation.api.entity.EmpMetricResult;
import com.epm.probation.api.entity.EmpNode;
import com.epm.probation.api.entity.EmpStandardState;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.MetricScoreCond;
import com.epm.probation.api.entity.MetricScoreRule;
import com.epm.probation.api.entity.Org;
import com.epm.probation.api.enums.ExecutorTypeEnum;
import com.epm.probation.api.enums.NavigatorTypeEnum;
import com.epm.probation.api.enums.NodeStatusEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.enums.PostStatusEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.enums.ScopeTypeEnum;
import com.epm.probation.api.vo.SchemeNodeTimeVO;
import com.epm.probation.api.vo.SchemeScopeVO;
import com.epm.probation.api.vo.SchemeStandardCondVO;
import com.epm.probation.api.vo.SchemeStandardVO;
import com.epm.probation.api.vo.SchemeVO;
import com.epm.probation.api.vo.SchemeValueMapVO;
import com.epm.probation.api.vo.TemplateMetricVO;
import com.epm.probation.api.vo.TemplateVO;
import com.epm.probation.biz.domain.AdminCheck;
import com.epm.probation.biz.domain.EmployeeProfile;
import com.epm.probation.biz.domain.HrbpAlertType;
import com.epm.probation.biz.domain.PostponeDateCalculator;
import com.epm.probation.biz.domain.RegularDateCalculator;
import com.epm.probation.biz.domain.SchemeMatcher;
import com.epm.probation.biz.domain.AdminOperationChecker;
import com.epm.probation.biz.mapper.EmpAiSummaryMapper;
import com.epm.probation.biz.mapper.EmpAssessmentMapper;
import com.epm.probation.biz.mapper.EmpConfigRefMapper;
import com.epm.probation.biz.mapper.EmpItemMapper;
import com.epm.probation.biz.mapper.EmpKeyMetricMapper;
import com.epm.probation.biz.mapper.EmpMetricResultMapper;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.mapper.EmpStandardStateMapper;
import com.epm.probation.biz.mapper.NodeRecordMapper;
import com.epm.probation.biz.service.IEmployeeSchemeService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IHrbpNoticeService;
import com.epm.probation.biz.service.IMetricService;
import com.epm.probation.biz.service.IOrgService;
import com.epm.probation.biz.service.ISchemeService;
import com.epm.probation.biz.service.ITemplateService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 员工方案匹配与固化服务实现
 *
 * <p>固化只写指针与执行位：方案/模板/指标的名称、权重、文案一律读版本表，
 * 员工侧不复制配置内容。这样改配置不影响已匹配员工，也不必为每人存一份配置。
 *
 * <p>重匹配必须**物理清空**旧产物：唯一键都带 {@code data_id}，逻辑删除后旧行仍占键，
 * 重新插入会撞唯一索引。
 */
@Slf4j
@Service
@AllArgsConstructor
public class EmployeeSchemeServiceImpl implements IEmployeeSchemeService {

    /**
     * 配置类型：方案
     */
    private static final int CONFIG_SCHEME = 1;

    /**
     * 配置类型：模板
     */
    private static final int CONFIG_TEMPLATE = 2;

    /**
     * 配置类型：指标
     */
    private static final int CONFIG_METRIC = 3;

    /**
     * 匹配方式：自动
     */
    private static final int MATCH_AUTO = 1;

    /**
     * 匹配状态：成功
     */
    private static final int MATCH_SUCCESS = 1;

    /**
     * 评估状态：评估中
     */
    private static final int ASSESS_RUNNING = 3;

    /**
     * 评估状态：不涉及
     */
    private static final int ASSESS_NOT_INVOLVED = 2;

    /**
     * AI 总结状态：未总结
     */
    private static final int AI_SUMMARY_NONE = 1;

    /**
     * AI 总结状态：不涉及
     */
    private static final int AI_SUMMARY_NOT_INVOLVED = 5;

    /**
     * 事项类型：试用期评估
     */
    private static final int ITEM_ASSESS = 2;

    /**
     * 事项状态：未开始
     */
    private static final int ITEM_NOT_STARTED = 1;

    /**
     * 标准达成状态：待判定
     */
    private static final int STANDARD_PENDING = 1;

    /**
     * 关键数据来源：指标计算
     */
    private static final int SOURCE_METRIC = 1;

    /**
     * 关键数据来源：转正标准
     */
    private static final int SOURCE_STANDARD = 2;

    /**
     * 关键数据来源：流程传值
     */
    private static final int SOURCE_VALUE = 4;

    /**
     * 偏移基准：入职日期
     */
    private static final int OFFSET_BASE_ENTRY = 1;

    private final IEmployeeService employeeService;
    private final IHrbpNoticeService hrbpNoticeService;

    private final ISchemeService schemeService;

    private final ITemplateService templateService;

    private final IMetricService metricService;

    private final IOrgService orgService;

    private final EmpConfigRefMapper configRefMapper;

    private final EmpItemMapper itemMapper;

    private final EmpNodeMapper nodeMapper;

    private final EmpMetricResultMapper metricResultMapper;

    private final EmpStandardStateMapper standardStateMapper;

    private final EmpKeyMetricMapper keyMetricMapper;

    private final NodeRecordMapper nodeRecordMapper;

    private final EmpAiSummaryMapper aiSummaryMapper;

    private final EmpAssessmentMapper assessmentMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void autoMatch(String dataId) {
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId), false);
        if (employee == null) {
            log.warn("方案匹配找不到员工主档，跳过，dataId={}", dataId);
            return;
        }
        autoMatch(employee);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void autoMatch(Employee employee) {
        SchemeTypeEnum schemeType = resolveSchemeType(employee.getPostStatus());
        if (schemeType == null) {
            log.warn("岗位状态无法判定方案类型，标记匹配异常，dataId={}，postStatus={}",
                    employee.getDataId(), employee.getPostStatus());
            employeeService.markMatchError(employee.getDataId());
            hrbpNoticeService.alert(employee, HrbpAlertType.MATCH_ERROR,
                    "岗位状态无法判定方案类型：" + employee.getPostStatus());
            return;
        }
        List<SchemeMatchCandidate> candidates = schemeService.listMatchCandidates(schemeType);
        SchemeMatchCandidate hit = SchemeMatcher.match(candidates, EmployeeProfile.of(employee),
                loadDeptPaths(candidates));
        if (hit == null) {
            log.warn("未匹配到适用方案，标记匹配异常，dataId={}，type={}", employee.getDataId(), schemeType);
            employeeService.markMatchError(employee.getDataId());
            hrbpNoticeService.alert(employee, HrbpAlertType.MATCH_ERROR,
                    "岗位状态无法判定方案类型：" + employee.getPostStatus());
            return;
        }
        freeze(employee, schemeService.detail(hit.getSchemeId()));
    }

    /**
     * 固化匹配结果
     *
     * @param employee 员工主档
     * @param scheme   命中的方案详情
     */
    private void freeze(Employee employee, SchemeVO scheme) {
        LocalDate regularDate = calcRegularDate(employee, scheme);
        patchEmployee(employee, scheme, regularDate);

        String dataId = employee.getDataId();
        boolean assessEnabled = ObjUtil.equals(scheme.getAssessEnabled(), IntConst.ONE);
        // 模板详情要用于三处（钉版本、指标得分位、关键数据），只查一次
        TemplateVO template = assessEnabled && scheme.getTemplateId() != null
                ? templateService.detail(scheme.getTemplateId()) : null;

        clearFrozen(dataId);
        writeConfigRefs(dataId, scheme, template);
        if (template != null) {
            Long itemId = writeItem(dataId, scheme.getTemplateId());
            writeNodes(employee, scheme, dataId, itemId, regularDate);
            writeMetricResults(dataId, template);
        }
        writeStandardStates(dataId, scheme);
        writeKeyMetrics(dataId, scheme, template);
    }

    /**
     * 预计转正日期
     *
     * @param employee 员工主档
     * @param scheme   方案
     * @return 预计转正日期
     */
    private LocalDate calcRegularDate(Employee employee, SchemeVO scheme) {
        if (SchemeTypeEnum.PROBATION == scheme.getSchemeType()) {
            return RegularDateCalculator.regularDateForProbation(
                    employee.getStartDate(), employee.getProbationEndDate());
        }
        return RegularDateCalculator.regularDateForIntern(employee.getStartDate(), scheme.getPassMonths());
    }

    /**
     * 回写方案赋值结果
     *
     * @param employee    员工主档
     * @param scheme      方案
     * @param regularDate 预计转正日期
     */
    private void patchEmployee(Employee employee, SchemeVO scheme, LocalDate regularDate) {
        boolean assessEnabled = ObjUtil.equals(scheme.getAssessEnabled(), IntConst.ONE);
        boolean aiEnabled = ObjUtil.equals(scheme.getAiEvalEnabled(), IntConst.ONE);
        LocalDate applyDate = RegularDateCalculator.applyDate(regularDate, scheme.getApplyDays());

        Employee patch = new Employee();
        patch.setSchemeId(scheme.getId());
        patch.setSchemeType(scheme.getSchemeType() == null ? null : scheme.getSchemeType().getCode());
        patch.setMatchType(MATCH_AUTO);
        patch.setMatchStatus(MATCH_SUCCESS);
        patch.setMatchTime(DateUtil.now());
        patch.setExpectedRegularDate(regularDate);
        patch.setApplyDate(applyDate);
        // 校验日按留存字段：设评估事项取「结果确认截止日 − 3 天」，未设取「申请日 − 3 天」【设计 4.5.1】
        patch.setVerifyDate(verifyDateOf(employee, scheme, regularDate, applyDate, assessEnabled));
        patch.setAssessRequired(assessEnabled ? IntConst.ONE : IntConst.ZERO);
        patch.setAiEvalEnabled(aiEnabled ? IntConst.ONE : IntConst.ZERO);
        patch.setAssessmentStatus(assessEnabled ? ASSESS_RUNNING : ASSESS_NOT_INVOLVED);
        patch.setAiSummaryStatus(aiEnabled ? AI_SUMMARY_NONE : AI_SUMMARY_NOT_INVOLVED);
        fillNavigator(patch, employee, scheme);
        if (!employeeService.updateWithVersion(employee, patch)) {
            throw new ServiceException("档案已被并发更新，方案匹配结果未写入：" + employee.getDataId());
        }
    }

    /**
     * 校验日：设评估事项取结果确认截止日前 3 天，未设取申请日前 3 天【设计 4.5.1】
     *
     * <p>与环节的日期算法保持一致：基准为入职日期时向后加偏移，基准为预计转正日期时向前减偏移。
     *
     * @param employee      员工主档
     * @param scheme        方案
     * @param regularDate   预计转正日期
     * @param applyDate     转正申请日期
     * @param assessEnabled 是否设评估事项
     * @return 校验日；关键日期缺失时返回 null
     */
    private LocalDate verifyDateOf(Employee employee, SchemeVO scheme, LocalDate regularDate,
                                   LocalDate applyDate, boolean assessEnabled) {
        // 与延期转正共用一套算法，避免两处提前天数或偏移基准漂移
        return PostponeDateCalculator.verifyDate(employee, scheme, regularDate, applyDate, assessEnabled);
    }

    /**
     * 解析领航员
     *
     * <p>按「谁担任领航员」取值：直属上级取员工主档、指定人员取方案配置、HRBP 取员工主档。
     * 取不到留空，不阻断匹配【需求 4.3.3「匹配不到则留空」】。
     *
     * @param patch    待更新实体
     * @param employee 员工主档
     * @param scheme   方案
     */
    private void fillNavigator(Employee patch, Employee employee, SchemeVO scheme) {
        NavigatorTypeEnum type = scheme.getNavigatorType();
        if (NavigatorTypeEnum.DIRECT_LEADER == type) {
            patch.setNavigatorId(employee.getLeaderId());
            patch.setNavigatorName(employee.getLeaderName());
        } else if (NavigatorTypeEnum.SPECIFIED == type) {
            patch.setNavigatorId(scheme.getNavigatorId());
            patch.setNavigatorName(scheme.getNavigatorName());
        } else if (NavigatorTypeEnum.HRBP == type) {
            patch.setNavigatorId(employee.getHrbpId());
            patch.setNavigatorName(employee.getHrbpName());
        }
    }

    /**
     * 物理清空旧固化产物
     *
     * @param dataId 数据ID
     */
    private void clearFrozen(String dataId) {
        configRefMapper.purgeByDataId(dataId);
        itemMapper.purgeByDataId(dataId);
        nodeMapper.purgeByDataId(dataId);
        metricResultMapper.purgeByDataId(dataId);
        standardStateMapper.purgeByDataId(dataId);
        keyMetricMapper.purgeByDataId(dataId);
    }

    /**
     * 写配置版本引用
     *
     * @param dataId   数据ID
     * @param scheme   方案
     * @param template 模板详情，未启用评估时为 null
     */
    private void writeConfigRefs(String dataId, SchemeVO scheme, TemplateVO template) {
        // 指标有几个就要写几行引用，逐条 insert 会把一次匹配放大成几十次往返
        List<EmpConfigRef> refs = new ArrayList<>();
        refs.add(ref(dataId, CONFIG_SCHEME, scheme.getConfigKey(),
                scheme.getId(), scheme.getVersion()));
        if (template != null) {
            refs.add(ref(dataId, CONFIG_TEMPLATE, template.getConfigKey(),
                    template.getId(), template.getVersion()));
            for (TemplateMetricVO metric : template.getMetrics()) {
                refs.add(ref(dataId, CONFIG_METRIC, metric.getMetricConfigKey(),
                        metric.getMetricId(), metric.getMetricVersion()));
            }
        }
        configRefMapper.insertBatch(refs);
    }

    /**
     * 构造版本引用
     *
     * @param dataId        数据ID
     * @param configType    配置类型
     * @param configKey     配置稳定标识
     * @param configId      版本行id
     * @param configVersion 版本号
     * @return 引用实体
     */
    private EmpConfigRef ref(String dataId, int configType, String configKey,
                             Long configId, Integer configVersion) {
        EmpConfigRef entity = new EmpConfigRef();
        // 自定义批量 SQL 不走 MyBatis-Plus 的 id 生成，主键必须在这里显式给
        entity.setId(IdWorker.getId());
        entity.setDataId(dataId);
        entity.setConfigType(configType);
        entity.setConfigKey(configKey);
        entity.setConfigId(configId);
        // 版本号仅审计用，非空即可：指标版本可能因数据迁移缺失，用 0 兜底不阻断固化
        entity.setConfigVersion(configVersion == null ? IntConst.ZERO : configVersion);
        return entity;
    }

    /**
     * 写试用期评估事项
     *
     * @param dataId     数据ID
     * @param templateId 模板版本行id
     * @return 事项主键
     */
    private Long writeItem(String dataId, Long templateId) {
        EmpItem item = new EmpItem();
        item.setDataId(dataId);
        item.setItemType(ITEM_ASSESS);
        item.setTemplateId(templateId);
        item.setItemStatus(ITEM_NOT_STARTED);
        item.setFinalAccounted(IntConst.ZERO);
        itemMapper.insert(item);
        return item.getId();
    }

    /**
     * 写两个环节
     *
     * @param employee    员工主档
     * @param scheme      方案
     * @param dataId      数据ID
     * @param itemId      事项主键
     * @param regularDate 预计转正日期
     */
    private void writeNodes(Employee employee, SchemeVO scheme, String dataId,
                            Long itemId, LocalDate regularDate) {
        if (scheme.getNodeTimes() == null || scheme.getNodeTimes().isEmpty()) {
            log.warn("方案未配置节点时间，无法生成环节，dataId={}，schemeId={}", dataId, scheme.getId());
            return;
        }
        LocalDate today = LocalDate.now();
        // 结果确认有前置（目标确认完成），生成时不能因为「已到开始日」就直接置进行中
        boolean hasTargetNode = scheme.getNodeTimes().stream()
                .anyMatch(item -> item.getNodeType() == NodeTypeEnum.TARGET_CONFIRM);
        int started = 0;
        for (SchemeNodeTimeVO nodeTime : scheme.getNodeTimes()) {
            if (nodeTime.getNodeType() == null) {
                continue;
            }
            boolean fromEntry = ObjUtil.equals(nodeTime.getOffsetBase(), OFFSET_BASE_ENTRY);
            LocalDate base = fromEntry ? employee.getStartDate() : regularDate;
            LocalDate startDate = RegularDateCalculator.offset(base, nodeTime.getStartOffset(), fromEntry);
            LocalDate endDate = RegularDateCalculator.offset(base, nodeTime.getEndOffset(), fromEntry);
            if (startDate == null || endDate == null) {
                log.warn("环节时间推算失败，跳过，dataId={}，nodeType={}", dataId, nodeTime.getNodeType());
                continue;
            }
            EmpNode node = new EmpNode();
            node.setDataId(dataId);
            node.setItemId(itemId);
            node.setNodeType(nodeTime.getNodeType().getCode());
            node.setSeqNo(nodeTime.getNodeType() == NodeTypeEnum.TARGET_CONFIRM ? IntConst.ONE : IntConst.TWO);
            fillExecutor(node, nodeTime.getNodeType(), employee);
            node.setStartDate(startDate);
            node.setEndDate(endDate);
            int status = RegularDateCalculator.nodeStatusOnCreate(startDate, today);
            if (status == NodeStatusEnum.IN_PROGRESS.getCode()
                    && nodeTime.getNodeType() == NodeTypeEnum.RESULT_CONFIRM && hasTargetNode) {
                // 前置未完成，先停在待开始；目标确认完成时由确认动作推进
                status = NodeStatusEnum.PENDING.getCode();
            }
            node.setStatus(status);
            nodeMapper.insert(node);
            if (status == NodeStatusEnum.IN_PROGRESS.getCode()) {
                started++;
            }
        }
        // 有环节生成即进行中时，事项同步进入进行中，避免首屏显示「未开始」却已可确认
        if (started > 0) {
            itemMapper.markInProgress(itemId);
        }
    }

    /**
     * 填环节执行人
     *
     * <p>默认口径（QD-25）：目标确认＝直属上级，结果确认＝被评估人；HR 保存前可调整。
     *
     * @param node     环节
     * @param nodeType 环节类型
     * @param employee 员工主档
     */
    private void fillExecutor(EmpNode node, NodeTypeEnum nodeType, Employee employee) {
        if (NodeTypeEnum.TARGET_CONFIRM == nodeType) {
            node.setExecutorType(ExecutorTypeEnum.DIRECT_LEADER.getCode());
            node.setExecutorId(employee.getLeaderId());
            node.setExecutorName(employee.getLeaderName());
        } else {
            node.setExecutorType(ExecutorTypeEnum.EMPLOYEE.getCode());
            node.setExecutorId(employee.getEmpId());
            node.setExecutorName(employee.getEmpName());
        }
    }

    /**
     * 写指标得分位
     *
     * @param dataId   数据ID
     * @param template 模板详情
     */
    private void writeMetricResults(String dataId, TemplateVO template) {
        if (template.getMetrics().isEmpty()) {
            return;
        }
        List<EmpMetricResult> results = new ArrayList<>(template.getMetrics().size());
        for (TemplateMetricVO metric : template.getMetrics()) {
            EmpMetricResult result = new EmpMetricResult();
            // 批量 SQL 不走 MyBatis-Plus 的 id 生成，主键必须显式给
            result.setId(IdWorker.getId());
            result.setDataId(dataId);
            result.setMetricId(metric.getMetricId());
            result.setSortNo(metric.getSortNo() == null ? IntConst.ZERO : metric.getSortNo());
            results.add(result);
        }
        // 固化前已清空旧产物，走 upsert 与汇算共用同一条批量语句
        metricResultMapper.upsertBatch(results);
    }

    /**
     * 写标准达成位
     *
     * @param dataId 数据ID
     * @param scheme 方案
     */
    private void writeStandardStates(String dataId, SchemeVO scheme) {
        if (scheme.getStandards() == null) {
            return;
        }
        for (SchemeStandardVO standard : scheme.getStandards()) {
            if (standard.getId() == null) {
                log.warn("标准缺少版本行id，跳过，dataId={}，seqNo={}", dataId, standard.getSeqNo());
                continue;
            }
            EmpStandardState state = new EmpStandardState();
            state.setDataId(dataId);
            state.setStandardId(standard.getId());
            state.setAchieveStatus(STANDARD_PENDING);
            standardStateMapper.insert(state);
        }
    }

    /**
     * 写关键考核数据集合
     *
     * <p>三类来源按「标准 → 指标 → 传值」顺序去重，来源位按或叠加。顺序决定页面上的展示分组，
     * 不按编码重排。
     *
     * @param dataId   数据ID
     * @param scheme   方案
     * @param template 模板详情，未启用评估时为 null
     */
    private void writeKeyMetrics(String dataId, SchemeVO scheme, TemplateVO template) {
        Map<String, Integer> sources = new LinkedHashMap<>();
        if (scheme.getStandards() != null) {
            for (SchemeStandardVO standard : scheme.getStandards()) {
                if (standard.getConds() == null) {
                    continue;
                }
                for (SchemeStandardCondVO cond : standard.getConds()) {
                    mergeSource(sources, cond.getMetricCode(), SOURCE_STANDARD);
                }
            }
        }
        if (template != null) {
            List<Long> metricIds = template.getMetrics().stream()
                    .map(TemplateMetricVO::getMetricId)
                    .toList();
            List<MetricScoreRule> rules = metricService.listRules(metricIds);
            List<Long> ruleIds = rules.stream().map(MetricScoreRule::getId).toList();
            List<MetricScoreCond> conds = ruleIds.isEmpty() ? List.of() : metricService.listConds(ruleIds);
            for (MetricScoreCond cond : conds) {
                mergeSource(sources, cond.getMetricCode(), SOURCE_METRIC);
            }
        }
        if (scheme.getValueMaps() != null) {
            for (SchemeValueMapVO valueMap : scheme.getValueMaps()) {
                mergeSource(sources, valueMap.getMetricCode(), SOURCE_VALUE);
            }
        }
        int sortNo = IntConst.ONE;
        for (Map.Entry<String, Integer> entry : sources.entrySet()) {
            EmpKeyMetric metric = new EmpKeyMetric();
            metric.setDataId(dataId);
            metric.setMetricCode(entry.getKey());
            metric.setSourceTypes(String.valueOf(entry.getValue()));
            metric.setSortNo(sortNo++);
            keyMetricMapper.insert(metric);
        }
    }

    /**
     * 合并来源位
     *
     * @param sources    来源集合
     * @param metricCode 考核数据编码
     * @param source     来源位
     */
    private void mergeSource(Map<String, Integer> sources, String metricCode, int source) {
        if (StrUtil.isBlank(metricCode)) {
            return;
        }
        sources.merge(metricCode, source, (left, right) -> left | right);
    }

    /**
     * 收集候选里引用的部门ID并查物化路径
     *
     * @param candidates 候选方案
     * @return 部门ID到物化路径
     */
    private Map<String, String> loadDeptPaths(List<SchemeMatchCandidate> candidates) {
        Set<String> deptIds = new HashSet<>();
        for (SchemeMatchCandidate candidate : candidates) {
            if (candidate.getScopes() == null) {
                continue;
            }
            for (SchemeScopeVO scope : candidate.getScopes()) {
                if (scope.getScopeType() != ScopeTypeEnum.DEPT
                        && scope.getScopeType() != ScopeTypeEnum.EXCLUDE_DEPT) {
                    continue;
                }
                if (scope.getValues() != null) {
                    deptIds.addAll(scope.getValues());
                }
            }
        }
        if (deptIds.isEmpty()) {
            return Map.of();
        }
        return orgService.listByDeptIds(deptIds).stream()
                .filter(org -> StrUtil.isNotBlank(org.getDeptPath()))
                .collect(Collectors.toMap(Org::getDeptId, Org::getDeptPath, (left, right) -> left));
    }

    /**
     * 岗位状态转方案类型
     *
     * @param postStatus 岗位状态
     * @return 方案类型；无法判定返回 null
     */
    private SchemeTypeEnum resolveSchemeType(String postStatus) {
        if (ObjUtil.equals(PostStatusEnum.TRIAL.getDesc(), postStatus)) {
            return SchemeTypeEnum.PROBATION;
        }
        if (ObjUtil.equals(PostStatusEnum.INTERN_TRIAL.getDesc(), postStatus)) {
            return SchemeTypeEnum.INTERN;
        }
        return null;
    }

    @Override
    public PostponePlan calculatePostpone(String dataId, LocalDate newRegularDate) {
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId));
        SchemeVO scheme = employee == null || employee.getSchemeId() == null
                ? null : schemeService.detail(employee.getSchemeId());
        AdminCheck check = PostponeDateCalculator.eligibility(employee, scheme, newRegularDate, LocalDate.now());
        if (!check.allowed()) {
            throw new ServiceException(check.reason());
        }

        LocalDate applyDate = RegularDateCalculator.applyDate(newRegularDate, scheme.getApplyDays());
        boolean assessEnabled = ObjUtil.equals(scheme.getAssessEnabled(), IntConst.ONE);
        LocalDate verifyDate = PostponeDateCalculator.verifyDate(
                employee, scheme, newRegularDate, applyDate, assessEnabled);
        Map<Integer, Long> nodeIds = nodeMapper.selectList(Wrappers.<EmpNode>lambdaQuery()
                        .eq(EmpNode::getDataId, dataId)).stream()
                .collect(Collectors.toMap(EmpNode::getNodeType, EmpNode::getId, (left, right) -> left));

        List<PostponePlan.PostponeNodeDate> nodes = new ArrayList<>();
        if (scheme.getNodeTimes() != null) {
            for (SchemeNodeTimeVO nodeTime : scheme.getNodeTimes()) {
                if (nodeTime.getNodeType() == null) {
                    continue;
                }
                Long nodeId = nodeIds.get(nodeTime.getNodeType().getCode());
                if (nodeId == null) {
                    continue;
                }
                PostponeDateCalculator.Window window =
                        PostponeDateCalculator.nodeWindow(employee, nodeTime, newRegularDate);
                if (window == null || window.startDate() == null || window.endDate() == null) {
                    continue;
                }
                PostponePlan.PostponeNodeDate item = new PostponePlan.PostponeNodeDate();
                item.setNodeId(nodeId);
                item.setStartDate(window.startDate());
                item.setEndDate(window.endDate());
                nodes.add(item);
            }
        }

        PostponePlan plan = new PostponePlan();
        plan.setExpectedRegularDate(newRegularDate);
        plan.setApplyDate(applyDate);
        plan.setVerifyDate(verifyDate);
        plan.setNodes(nodes);
        return plan;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rematch(String dataId) {
        Employee employee = requireManualEligible(dataId);
        resetProgress(employee);
        // 主档已带乐观锁清空，重新读取后再匹配，避免用旧版本号写回
        autoMatch(reload(dataId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assign(String dataId, Long schemeId) {
        Employee employee = requireManualEligible(dataId);
        if (schemeId == null) {
            throw new ServiceException("请选择方案");
        }
        SchemeVO scheme = schemeService.detail(schemeId);
        if (scheme == null || !ObjUtil.equals(scheme.getStatus(), IntConst.ONE)) {
            throw new ServiceException("方案不存在或已停用");
        }
        SchemeTypeEnum expected = resolveSchemeType(employee.getPostStatus());
        if (expected != scheme.getSchemeType()) {
            throw new ServiceException("方案类型与员工岗位状态不匹配");
        }
        resetProgress(employee);
        freeze(reload(dataId), scheme);
    }

    /**
     * 管理端方案调整的前置条件
     */
    private Employee requireManualEligible(String dataId) {
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId), false);
        AdminCheck check = AdminOperationChecker.check(employee);
        if (!check.allowed()) {
            throw new ServiceException(check.reason());
        }
        return employee;
    }

    private Employee reload(String dataId) {
        return employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId), false);
    }

    /**
     * 物理清空固化产物与执行进度，再清空主档关联字段
     *
     * <p>考核数据不在这里删除：它不是方案进度，下个取数任务会按新关键数据集合覆盖。
     */
    private void resetProgress(Employee employee) {
        String dataId = employee.getDataId();
        clearFrozen(dataId);
        nodeRecordMapper.purgeByDataId(dataId);
        aiSummaryMapper.purgeByDataId(dataId);
        assessmentMapper.purgeByDataId(dataId);
        if (!employeeService.clearAssignment(employee)) {
            throw new ServiceException("档案已被并发更新，请刷新后重试");
        }
    }
}
