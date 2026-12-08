package com.epm.probation.biz.service.impl;

import com.epm.common.core.utils.EnumUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.entity.EmpItem;
import com.epm.probation.api.entity.EmpMetricResult;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.EmpNode;
import com.epm.probation.api.entity.EmpStandardState;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.NodeRecord;
import com.epm.probation.api.entity.Scheme;
import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.CompleteModeEnum;
import com.epm.probation.api.enums.ExecutorTypeEnum;
import com.epm.probation.api.enums.FlowStatusEnum;
import com.epm.probation.api.enums.ItemStatusEnum;
import com.epm.probation.api.enums.ItemTypeEnum;
import com.epm.probation.api.enums.MetricTypeEnum;
import com.epm.probation.api.enums.NodeActionEnum;
import com.epm.probation.api.enums.NodeStatusEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.enums.StandardAchieveEnum;
import com.epm.probation.api.vo.AssessmentMetricVO;
import com.epm.probation.api.vo.AssessmentProjectVO;
import com.epm.probation.api.vo.AssessmentVO;
import com.epm.probation.api.vo.MetricCondVO;
import com.epm.probation.api.vo.MetricRuleVO;
import com.epm.probation.api.vo.MyItemVO;
import com.epm.probation.api.vo.MyProbationVO;
import com.epm.probation.api.vo.MyStandardVO;
import com.epm.probation.api.vo.NodeRecordVO;
import com.epm.probation.api.vo.NodeVO;
import com.epm.probation.api.vo.SchemeStandardVO;
import com.epm.probation.api.vo.SchemeVO;
import com.epm.probation.api.vo.TemplateMetricVO;
import com.epm.probation.api.vo.TemplateVO;
import com.epm.probation.biz.domain.AiConsistencyCalculator;
import com.epm.probation.biz.domain.NodeConfirmChecker;
import com.epm.probation.biz.mapper.EmpMetricResultMapper;
import com.epm.probation.biz.mapper.EmpMetricValueMapper;
import com.epm.probation.biz.mapper.EmpStandardStateMapper;
import com.epm.probation.biz.mapper.NodeRecordMapper;
import com.epm.probation.biz.service.IEmpItemService;
import com.epm.probation.biz.service.IEmployeeIdentityService;
import com.epm.probation.biz.service.IEmployeeQueryService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IMetricDictService;
import com.epm.probation.biz.service.INodeService;
import com.epm.probation.biz.service.ISchemeService;
import com.epm.probation.biz.service.ITemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 员工端试用期查询实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeQueryServiceImpl implements IEmployeeQueryService {

    /**
     * Tab：转正标准，始终可见
     */
    private static final String TAB_STANDARD = "STANDARD";

    /**
     * Tab：试用期评估
     */
    private static final String TAB_ASSESS = "ASSESS";

    /**
     * Tab：带教计划
     */
    private static final String TAB_MENTOR = "MENTOR";

    /**
     * Tab：门店学习
     */
    private static final String TAB_STORE = "STORE";

    /**
     * 无值占位
     */
    private static final String EMPTY_VALUE = "—";

    /**
     * 多个考核数据的连接符
     */
    private static final String VALUE_SEPARATOR = "；";

    /**
     * 文案日期格式
     */
    private static final DateTimeFormatter TIP_DATE = DateTimeFormatter.ofPattern("M月d日");

    private final IEmployeeService employeeService;

    private final IEmpItemService empItemService;

    private final INodeService nodeService;

    private final ISchemeService schemeService;

    private final ITemplateService templateService;

    private final IEmployeeIdentityService identityService;

    private final IMetricDictService metricDictService;

    private final EmpStandardStateMapper standardStateMapper;

    private final EmpMetricResultMapper metricResultMapper;

    private final EmpMetricValueMapper metricValueMapper;

    private final NodeRecordMapper nodeRecordMapper;

    @Override
    public MyProbationVO myProbation() {
        Employee employee = currentProbation();
        if (employee == null) {
            return null;
        }
        List<EmpItem> items = listItems(employee.getDataId());
        if (items.isEmpty() && !hasStandard(employee.getDataId())) {
            // 需求 6.4(1)：既没有转正标准也没有事项时不展示「我的试用期」
            return null;
        }
        List<EmpNode> nodes = listNodes(employee.getDataId());
        Scheme scheme = employee.getSchemeId() == null ? null : schemeService.getById(employee.getSchemeId());

        MyProbationVO vo = new MyProbationVO();
        vo.setDataId(employee.getDataId());
        vo.setEmpId(employee.getEmpId());
        vo.setEmpName(employee.getEmpName());
        vo.setProbationStatus(ProbationStatusEnum.of(employee.getProbationStatus()));
        vo.setProbationStatusName(EnumUtil.desc(vo.getProbationStatus()));
        vo.setFlowStatus(FlowStatusEnum.of(employee.getFlowStatus()));
        vo.setFlowStatusName(EnumUtil.desc(vo.getFlowStatus()));
        vo.setSchemeType(SchemeTypeEnum.of(employee.getSchemeType()));
        vo.setSchemeTypeName(EnumUtil.desc(vo.getSchemeType()));
        vo.setSchemeName(scheme == null ? null : scheme.getSchemeName());
        vo.setAiResult(AiResultEnum.of(employee.getAiResult()));
        vo.setConsistency(AiConsistencyCalculator.calculate(employee.getAiResult(),
                employee.getProbationStatus()));
        vo.setExpectedRegularDate(employee.getExpectedRegularDate());
        vo.setApplyDays(scheme == null ? null : scheme.getApplyDays());
        vo.setTip(buildTip(vo, employee));
        vo.setTabs(buildTabs(items));
        vo.setDefaultTab(defaultTab(items));
        vo.setItems(toItemVos(items, nodes));
        vo.setStandards(standards(employee));
        return vo;
    }

    @Override
    public List<MyItemVO> myItems() {
        Employee employee = currentProbation();
        if (employee == null) {
            return List.of();
        }
        return toItemVos(listItems(employee.getDataId()), listNodes(employee.getDataId()));
    }

    @Override
    public AssessmentVO assessment(String dataId) {
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId));
        if (employee == null) {
            return null;
        }
        String operatorEmpId = identityService.currentEmpId();
        List<EmpNode> nodes = listNodes(dataId);
        if (!canView(employee, nodes, operatorEmpId)) {
            // 需求 6.4(4)：无权限展示空页面，不返回「无权限」以免暴露数据是否存在
            return null;
        }

        EmpItem item = empItemService.getOne(Wrappers.<EmpItem>lambdaQuery()
                .eq(EmpItem::getDataId, dataId)
                .eq(EmpItem::getItemType, ItemTypeEnum.ASSESSMENT.getCode()));
        SchemeTypeEnum schemeType = SchemeTypeEnum.of(employee.getSchemeType());

        AssessmentVO vo = new AssessmentVO();
        vo.setDataId(dataId);
        vo.setTitle(titleOf(schemeType));
        vo.setSchemeType(schemeType);
        vo.setSchemeTypeName(EnumUtil.desc(schemeType));
        vo.setNodes(nodes.stream().map(node -> toNodeVo(node, operatorEmpId)).toList());
        vo.setCurrentNodeName(currentNodeName(nodes));
        vo.setCompleted(!nodes.isEmpty() && nodes.stream().allMatch(node -> NodeStatusEnum.isFinal(node.getStatus())));
        vo.setFinalScore(finalScore(item, employee));
        vo.setProjects(item == null || item.getTemplateId() == null
                ? List.of() : buildProjects(dataId, item.getTemplateId()));
        vo.setRecords(buildRecords(dataId));
        return vo;
    }

    /**
     * 查询当前登录人的试用中记录
     *
     * @return 试用中记录，没有返回 null
     */
    private Employee currentProbation() {
        return employeeService.findProbation(identityService.currentEmpId());
    }

    /**
     * 转正标准 tab：方案标准 + 达成状态（口径与管理端详情一致）
     */
    private List<MyStandardVO> standards(Employee employee) {
        if (employee.getSchemeId() == null) {
            return List.of();
        }
        SchemeVO scheme = schemeService.detail(employee.getSchemeId());
        if (scheme == null || CollUtil.isEmpty(scheme.getStandards())) {
            return List.of();
        }
        Map<Long, EmpStandardState> states = standardStateMapper.selectList(
                        Wrappers.<EmpStandardState>lambdaQuery()
                                .eq(EmpStandardState::getDataId, employee.getDataId()))
                .stream().collect(Collectors.toMap(EmpStandardState::getStandardId,
                        Function.identity(), (a, b) -> a));
        List<MyStandardVO> rows = new ArrayList<>();
        for (SchemeStandardVO standard : scheme.getStandards().stream()
                .sorted(Comparator.comparing(SchemeStandardVO::getSeqNo,
                        Comparator.nullsLast(Comparator.naturalOrder()))).toList()) {
            MyStandardVO row = new MyStandardVO();
            row.setSeqNo(standard.getSeqNo());
            row.setStandardText(standard.getStandardText());
            EmpStandardState state = states.get(standard.getId());
            StandardAchieveEnum achieve = state == null
                    ? null : StandardAchieveEnum.of(state.getAchieveStatus());
            row.setAchieveStatusName(achieve == null ? "待判定" : achieve.getDesc());
            row.setAchieved(achieve == StandardAchieveEnum.ACHIEVED);
            rows.add(row);
        }
        return rows;
    }

    private boolean hasStandard(String dataId) {
        return standardStateMapper.selectCount(Wrappers.<EmpStandardState>lambdaQuery()
                .eq(EmpStandardState::getDataId, dataId)) > IntConst.ZERO;
    }

    /**
     * 查事项
     *
     * @param dataId 数据ID
     * @return 事项列表
     */
    private List<EmpItem> listItems(String dataId) {
        return empItemService.list(Wrappers.<EmpItem>lambdaQuery()
                .eq(EmpItem::getDataId, dataId)
                .orderByAsc(EmpItem::getItemType));
    }

    /**
     * 查环节
     *
     * @param dataId 数据ID
     * @return 环节列表，按顺序
     */
    private List<EmpNode> listNodes(String dataId) {
        return nodeService.list(Wrappers.<EmpNode>lambdaQuery()
                .eq(EmpNode::getDataId, dataId)
                .orderByAsc(EmpNode::getSeqNo));
    }

    /**
     * 是否有权查看评估详情
     *
     * <p>本人或任一环节执行人。管辖范围随数据权限实现，见接口注释。
     *
     * @param employee     员工主档
     * @param nodes        环节列表
     * @param operatorEmpId 当前登录人员工ID
     * @return 是否有权
     */
    private boolean canView(Employee employee, List<EmpNode> nodes, String operatorEmpId) {
        if (ObjUtil.equals(employee.getEmpId(), operatorEmpId)) {
            return true;
        }
        return nodes.stream().anyMatch(node -> ObjUtil.equals(node.getExecutorId(), operatorEmpId));
    }

    /**
     * 组装事项 VO
     *
     * @param items 事项列表
     * @param nodes 该员工全部环节
     * @return 事项 VO 列表
     */
    private List<MyItemVO> toItemVos(List<EmpItem> items, List<EmpNode> nodes) {
        String operatorEmpId = identityService.currentEmpId();
        // 先按事项分组再遍历：原实现每个事项都全量扫一遍环节，事项×环节的复杂度没必要
        Map<Long, List<EmpNode>> nodesByItem = nodes.stream()
                .filter(node -> node.getItemId() != null)
                .collect(Collectors.groupingBy(EmpNode::getItemId, LinkedHashMap::new, Collectors.toList()));
        List<MyItemVO> result = new ArrayList<>(items.size());
        for (EmpItem item : items) {
            List<EmpNode> itemNodes = nodesByItem.getOrDefault(item.getId(), List.of());
            ItemTypeEnum type = ItemTypeEnum.of(item.getItemType());
            ItemStatusEnum status = ItemStatusEnum.of(item.getItemStatus());

            MyItemVO vo = new MyItemVO();
            vo.setId(item.getId());
            vo.setItemType(type);
            vo.setItemTypeName(EnumUtil.desc(type));
            vo.setItemStatus(status);
            vo.setItemStatusName(EnumUtil.desc(status));
            vo.setStartDate(itemNodes.stream().map(EmpNode::getStartDate).filter(ObjUtil::isNotEmpty)
                    .min(Comparator.naturalOrder()).orElse(null));
            vo.setEndDate(itemNodes.stream().map(EmpNode::getEndDate).filter(ObjUtil::isNotEmpty)
                    .max(Comparator.naturalOrder()).orElse(null));
            vo.setExecutorNames(itemNodes.stream().map(EmpNode::getExecutorName)
                    .filter(StrUtil::isNotBlank).distinct().toList());
            vo.setNodes(itemNodes.stream().map(node -> toNodeVo(node, operatorEmpId)).toList());
            result.add(vo);
        }
        return result;
    }

    /**
     * 组装环节 VO
     *
     * @param node          环节
     * @param operatorEmpId 当前登录人员工ID
     * @return 环节 VO
     */
    private NodeVO toNodeVo(EmpNode node, String operatorEmpId) {
        NodeVO vo = new NodeVO();
        vo.setId(node.getId());
        vo.setNodeType(NodeTypeEnum.of(node.getNodeType()));
        vo.setNodeTypeName(EnumUtil.desc(vo.getNodeType()));
        vo.setSeqNo(node.getSeqNo());
        vo.setExecutorType(ExecutorTypeEnum.of(node.getExecutorType()));
        vo.setExecutorTypeName(EnumUtil.desc(vo.getExecutorType()));
        vo.setExecutorId(node.getExecutorId());
        vo.setExecutorName(node.getExecutorName());
        vo.setStartDate(node.getStartDate());
        vo.setEndDate(node.getEndDate());
        vo.setStatus(NodeStatusEnum.of(node.getStatus()));
        vo.setStatusName(EnumUtil.desc(vo.getStatus()));
        vo.setCompleteTime(node.getCompleteTime());
        vo.setCompleteMode(CompleteModeEnum.of(node.getCompleteMode()));
        vo.setCompleteModeName(EnumUtil.desc(vo.getCompleteMode()));
        vo.setCanConfirm(NodeConfirmChecker.check(node, operatorEmpId, LocalDate.now()).allowed());
        return vo;
    }

    /**
     * 当前环节名称
     *
     * @param nodes 环节列表
     * @return 全部完成时为「已完成」，否则取第一个未终态环节的名称
     */
    private String currentNodeName(List<EmpNode> nodes) {
        if (nodes.isEmpty()) {
            return EMPTY_VALUE;
        }
        if (nodes.stream().allMatch(node -> NodeStatusEnum.isFinal(node.getStatus()))) {
            return "已完成";
        }
        return nodes.stream()
                .filter(node -> !NodeStatusEnum.isFinal(node.getStatus()))
                .map(node -> EnumUtil.desc(NodeTypeEnum.class, node.getNodeType()))
                .findFirst()
                .orElse(EMPTY_VALUE);
    }

    /**
     * 评估得分
     *
     * <p>事项得分优先：汇算结果先写事项，员工主档的最终得分是转正判定用的同一份值，
     * 两者不一致时以事项为准（它才是评估表的产出）。
     *
     * @param item     事项
     * @param employee 员工主档
     * @return 得分，未出分为 null
     */
    private BigDecimal finalScore(EmpItem item, Employee employee) {
        if (item != null && item.getFinalScore() != null) {
            return item.getFinalScore();
        }
        return employee.getFinalScore();
    }

    /**
     * 组装评估表项目分组
     *
     * @param dataId     数据ID
     * @param templateId 模板版本行id
     * @return 项目分组
     */
    private List<AssessmentProjectVO> buildProjects(String dataId, Long templateId) {
        TemplateVO template = templateService.detail(templateId);
        if (template == null || CollUtil.isEmpty(template.getMetrics())) {
            return List.of();
        }
        Map<Long, EmpMetricResult> resultMap = metricResultMapper.selectList(
                        Wrappers.<EmpMetricResult>lambdaQuery().eq(EmpMetricResult::getDataId, dataId))
                .stream().collect(Collectors.toMap(EmpMetricResult::getMetricId, Function.identity()));
        Map<String, EmpMetricValue> valueMap = metricValueMapper.selectList(
                        Wrappers.<EmpMetricValue>lambdaQuery().eq(EmpMetricValue::getDataId, dataId))
                .stream().collect(Collectors.toMap(EmpMetricValue::getMetricCode, Function.identity()));
        Map<String, String> dictNames = metricDictService.nameMap(valueMap.keySet());

        Map<String, List<TemplateMetricVO>> grouped = template.getMetrics().stream()
                .collect(Collectors.groupingBy(metric -> StrUtil.defaultIfBlank(metric.getCategoryName(), "未分类"),
                        LinkedHashMap::new, Collectors.toList()));
        int seqNo = 0;
        List<AssessmentProjectVO> projects = new ArrayList<>(grouped.size());
        for (Map.Entry<String, List<TemplateMetricVO>> entry : grouped.entrySet()) {
            AssessmentProjectVO project = new AssessmentProjectVO();
            project.setProjectName(entry.getKey());
            project.setWeight(entry.getValue().stream()
                    .filter(metric -> MetricTypeEnum.EVALUATION == metric.getMetricType())
                    .map(TemplateMetricVO::getWeight)
                    .filter(ObjUtil::isNotEmpty)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            List<AssessmentMetricVO> metrics = new ArrayList<>(entry.getValue().size());
            for (TemplateMetricVO metric : entry.getValue()) {
                seqNo++;
                metrics.add(toMetricVo(seqNo, metric, resultMap.get(metric.getMetricId()), valueMap, dictNames));
            }
            project.setMetrics(metrics);
            projects.add(project);
        }
        return projects;
    }

    /**
     * 组装评估表指标行
     *
     * @param seqNo    序号
     * @param metric   模板指标
     * @param result   得分位
     * @param valueMap 考核数据值
     * @param dictNames 考核数据名称
     * @return 指标行
     */
    private AssessmentMetricVO toMetricVo(int seqNo, TemplateMetricVO metric, EmpMetricResult result,
                                          Map<String, EmpMetricValue> valueMap, Map<String, String> dictNames) {
        AssessmentMetricVO vo = new AssessmentMetricVO();
        vo.setSeqNo(seqNo);
        vo.setMetricName(metric.getMetricName());
        vo.setMetricTypeName(metric.getMetricTypeName());
        vo.setMetricDesc(metric.getMetricDesc());
        vo.setStandardText(metric.getStandardText());
        vo.setWeight(metric.getWeight());
        vo.setResultText(buildResultText(metric, valueMap, dictNames));
        vo.setScore(result == null ? null : result.getHitScore());
        return vo;
    }

    /**
     * 组装「完成结果」列
     *
     * <p>只取规则条件里真正引用的考核数据：指标可能关联多项数据，全部列出会把列撑爆；
     * 单项时只显示值，多项时带上名称。
     *
     * @param metric   模板指标
     * @param valueMap 考核数据值
     * @param dictNames 数据名称
     * @return 结果文案，无值时返回破折号
     */
    private String buildResultText(TemplateMetricVO metric, Map<String, EmpMetricValue> valueMap,
                                   Map<String, String> dictNames) {
        if (CollUtil.isEmpty(metric.getRules())) {
            return EMPTY_VALUE;
        }
        Set<String> codes = new LinkedHashSet<>();
        for (MetricRuleVO rule : metric.getRules()) {
            if (CollUtil.isEmpty(rule.getConds())) {
                continue;
            }
            for (MetricCondVO cond : rule.getConds()) {
                if (StrUtil.isNotBlank(cond.getMetricCode())) {
                    codes.add(cond.getMetricCode());
                }
            }
        }
        List<String> parts = new ArrayList<>(codes.size());
        for (String code : codes) {
            EmpMetricValue value = valueMap.get(code);
            String text = valueText(value);
            if (text == null) {
                continue;
            }
            parts.add(codes.size() > IntConst.ONE ? dictNames.getOrDefault(code, code) + "：" + text : text);
        }
        return parts.isEmpty() ? EMPTY_VALUE : String.join(VALUE_SEPARATOR, parts);
    }

    /**
     * 取考核数据的展示值
     *
     * @param value 考核数据
     * @return 展示值，无值返回 null
     */
    private String valueText(EmpMetricValue value) {
        if (value == null || !IntConst.ONE.equals(value.getHasValue())) {
            return null;
        }
        if (StrUtil.isNotBlank(value.getTextValue())) {
            return value.getTextValue();
        }
        return value.getNumValue() == null ? null : value.getNumValue().stripTrailingZeros().toPlainString();
    }

    /**
     * 组装流程记录（时间倒序）
     *
     * @param dataId 数据ID
     * @return 流程记录
     */
    private List<NodeRecordVO> buildRecords(String dataId) {
        return nodeRecordMapper.selectList(Wrappers.<NodeRecord>lambdaQuery()
                        .eq(NodeRecord::getDataId, dataId)
                        .orderByDesc(NodeRecord::getOperateTime))
                .stream().map(record -> {
                    NodeRecordVO vo = new NodeRecordVO();
                    vo.setNodeType(NodeTypeEnum.of(record.getNodeType()));
                    vo.setNodeTypeName(EnumUtil.desc(vo.getNodeType()));
                    vo.setActionType(NodeActionEnum.of(record.getActionType()));
                    vo.setActionTypeName(EnumUtil.desc(vo.getActionType()));
                    vo.setOperatorName(record.getOperatorName());
                    vo.setOperateTime(record.getOperateTime());
                    vo.setRemark(record.getRemark());
                    return vo;
                }).toList();
    }

    /**
     * 首屏文案【需求 6.4(2)】
     *
     * @param vo       首屏数据
     * @param employee 员工主档
     * @return 文案
     */
    private String buildTip(MyProbationVO vo, Employee employee) {
        boolean intern = SchemeTypeEnum.INTERN == vo.getSchemeType();
        FlowStatusEnum flowStatus = vo.getFlowStatus();
        boolean passed = flowStatus == FlowStatusEnum.PENDING_EFFECT
                || flowStatus == FlowStatusEnum.EFFECTIVE
                || flowStatus == FlowStatusEnum.EFFECT_FAILED;
        if (passed) {
            return intern ? "恭喜你，已通过考核期评估！" : "恭喜你，已通过转正评估！";
        }
        if (employee.getExpectedRegularDate() == null) {
            return "试用期评估进行中，请及时跟进目标达成情况~";
        }
        String action = intern ? "通过考核期" : "转正";
        String apply = intern ? "评估申请" : "转正申请";
        int days = vo.getApplyDays() == null ? IntConst.ZERO : vo.getApplyDays();
        return String.format("预计%s%s，系统将提前%d天发起%s，请及时跟进目标达成情况~",
                employee.getExpectedRegularDate().format(TIP_DATE), action, days, apply);
    }

    /**
     * 可见 tab：转正标准始终显示，其余按事项是否存在
     *
     * @param items 事项列表
     * @return tab 编码
     */
    private List<String> buildTabs(List<EmpItem> items) {
        List<String> tabs = new ArrayList<>();
        tabs.add(TAB_STANDARD);
        for (EmpItem item : items) {
            ItemTypeEnum type = ItemTypeEnum.of(item.getItemType());
            if (type == ItemTypeEnum.ASSESSMENT && !tabs.contains(TAB_ASSESS)) {
                tabs.add(TAB_ASSESS);
            }
            if (type == ItemTypeEnum.MENTOR_PLAN && !tabs.contains(TAB_MENTOR)) {
                tabs.add(TAB_MENTOR);
            }
            if (type == ItemTypeEnum.STORE_STUDY && !tabs.contains(TAB_STORE)) {
                tabs.add(TAB_STORE);
            }
        }
        return tabs;
    }

    /**
     * 默认选中 tab：评估事项已设置且未完成时选「试用期评估」，否则「转正标准」
     *
     * @param items 事项列表
     * @return tab 编码
     */
    private String defaultTab(List<EmpItem> items) {
        boolean assessing = items.stream()
                .anyMatch(item -> ItemTypeEnum.ASSESSMENT.getCode().equals(item.getItemType())
                        && !ItemStatusEnum.COMPLETED.getCode().equals(item.getItemStatus()));
        return assessing ? TAB_ASSESS : TAB_STANDARD;
    }

    /**
     * 评估页标题
     *
     * @param schemeType 方案类型
     * @return 标题
     */
    private String titleOf(SchemeTypeEnum schemeType) {
        return schemeType == SchemeTypeEnum.INTERN ? "实习生考核期目标评估" : "新员工试用期目标评估";
    }

}
