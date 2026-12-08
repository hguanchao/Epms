package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.epm.probation.api.entity.EmpItem;
import com.epm.probation.api.entity.EmpMetricResult;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.EmpNode;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.Scheme;
import com.epm.probation.api.enums.ItemStatusEnum;
import com.epm.probation.api.enums.ItemTypeEnum;
import com.epm.probation.api.enums.MetricTypeEnum;
import com.epm.probation.api.enums.NodeStatusEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.vo.AssessmentMetricVO;
import com.epm.probation.api.vo.AssessmentVO;
import com.epm.probation.api.vo.MetricCondVO;
import com.epm.probation.api.vo.MetricRuleVO;
import com.epm.probation.api.vo.MyProbationVO;
import com.epm.probation.api.vo.TemplateMetricVO;
import com.epm.probation.api.vo.TemplateVO;
import com.epm.probation.biz.mapper.EmpMetricResultMapper;
import com.epm.probation.biz.mapper.EmpMetricValueMapper;
import com.epm.probation.biz.mapper.EmpStandardStateMapper;
import com.epm.probation.biz.mapper.NodeRecordMapper;
import com.epm.probation.biz.service.IEmpItemService;
import com.epm.probation.biz.service.IEmployeeIdentityService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IMetricDictService;
import com.epm.probation.biz.service.INodeService;
import com.epm.probation.biz.service.ISchemeService;
import com.epm.probation.biz.service.ITemplateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 员工端查询测试
 *
 * <p>三个容易错的点：不满足展示条件要返回空而不是造一个空壳；无权限看评估详情要返回空；
 * 「完成结果」列的拼法（单项只显示值、多项带名称、无值破折号）。
 */
class EmployeeQueryServiceImplTest {

    private static final String EMP_ID = "E10086";

    private static final String DATA_ID = "A001_E10086";

    private final IEmployeeService employeeService = mock(IEmployeeService.class);

    private final IEmpItemService empItemService = mock(IEmpItemService.class);

    private final INodeService nodeService = mock(INodeService.class);

    private final ISchemeService schemeService = mock(ISchemeService.class);

    private final ITemplateService templateService = mock(ITemplateService.class);

    private final IEmployeeIdentityService identityService = mock(IEmployeeIdentityService.class);

    private final IMetricDictService metricDictService = mock(IMetricDictService.class);

    private final EmpStandardStateMapper standardStateMapper = mock(EmpStandardStateMapper.class);

    private final EmpMetricResultMapper metricResultMapper = mock(EmpMetricResultMapper.class);

    private final EmpMetricValueMapper metricValueMapper = mock(EmpMetricValueMapper.class);

    private final NodeRecordMapper nodeRecordMapper = mock(NodeRecordMapper.class);

    private final EmployeeQueryServiceImpl service = new EmployeeQueryServiceImpl(employeeService,
            empItemService, nodeService, schemeService, templateService, identityService,
            metricDictService, standardStateMapper, metricResultMapper, metricValueMapper,
            nodeRecordMapper);

    @BeforeEach
    void setUp() {
        when(identityService.currentEmpId()).thenReturn(EMP_ID);
        when(metricDictService.nameMap(anyCollection())).thenReturn(Map.of());
        when(metricResultMapper.selectList(anyWrapper())).thenReturn(List.of());
        when(metricValueMapper.selectList(anyWrapper())).thenReturn(List.of());
        when(nodeRecordMapper.selectList(anyWrapper())).thenReturn(List.of());
    }

    @Test
    @DisplayName("没有试用中记录时首屏返回空")
    void myProbation_noEmployee_returnsNull() {
        when(employeeService.findProbation(EMP_ID)).thenReturn(null);

        assertNull(service.myProbation());
    }

    @Test
    @DisplayName("既无转正标准也无事项时不展示我的试用期")
    void myProbation_nothingConfigured_returnsNull() {
        when(employeeService.findProbation(EMP_ID)).thenReturn(employee(SchemeTypeEnum.PROBATION));
        when(empItemService.list(anyWrapper())).thenReturn(List.of());
        when(standardStateMapper.selectCount(anyWrapper())).thenReturn(0L);

        assertNull(service.myProbation());
    }

    @Test
    @DisplayName("实习生首屏文案取考核期口径，tab 与默认选中随事项")
    void myProbation_intern_buildsTipAndTabs() {
        Employee employee = employee(SchemeTypeEnum.INTERN);
        employee.setExpectedRegularDate(LocalDate.of(2026, 12, 31));
        when(employeeService.findProbation(EMP_ID)).thenReturn(employee);
        when(empItemService.list(anyWrapper())).thenReturn(List.of(assessmentItem(ItemStatusEnum.IN_PROGRESS)));
        when(standardStateMapper.selectCount(anyWrapper())).thenReturn(1L);
        when(nodeService.list(anyWrapper())).thenReturn(List.of(node(NodeTypeEnum.TARGET_CONFIRM,
                NodeStatusEnum.IN_PROGRESS)));
        Scheme scheme = new Scheme();
        scheme.setSchemeName("实习生标准方案");
        scheme.setApplyDays(7);
        when(schemeService.getById(employee.getSchemeId())).thenReturn(scheme);

        MyProbationVO vo = service.myProbation();

        assertNotNull(vo);
        assertEquals("预计12月31日通过考核期，系统将提前7天发起评估申请，请及时跟进目标达成情况~", vo.getTip());
        assertEquals(List.of("STANDARD", "ASSESS"), vo.getTabs());
        assertEquals("ASSESS", vo.getDefaultTab());
        assertEquals(1, vo.getItems().size());
        assertEquals("张三", vo.getItems().get(0).getExecutorNames().get(0));
    }

    @Test
    @DisplayName("本人或执行人之外的人看评估详情返回空")
    void assessment_outsider_returnsNull() {
        Employee employee = employee(SchemeTypeEnum.PROBATION);
        employee.setEmpId("E10000");
        when(employeeService.getOne(anyWrapper())).thenReturn(employee);
        EmpNode node = node(NodeTypeEnum.RESULT_CONFIRM, NodeStatusEnum.COMPLETED);
        node.setExecutorId("E99999");
        when(nodeService.list(anyWrapper())).thenReturn(List.of(node));

        assertNull(service.assessment(DATA_ID));
    }

    @Test
    @DisplayName("评估详情按项目分组，完成结果单项显示值、多项带名称")
    void assessment_groupsProjectsAndBuildsResultText() {
        Employee employee = employee(SchemeTypeEnum.PROBATION);
        when(employeeService.getOne(anyWrapper())).thenReturn(employee);
        when(nodeService.list(anyWrapper())).thenReturn(List.of(
                node(NodeTypeEnum.TARGET_CONFIRM, NodeStatusEnum.COMPLETED),
                node(NodeTypeEnum.RESULT_CONFIRM, NodeStatusEnum.COMPLETED)));
        EmpItem item = assessmentItem(ItemStatusEnum.COMPLETED);
        item.setFinalScore(new BigDecimal("88.50"));
        when(empItemService.getOne(anyWrapper())).thenReturn(item);

        TemplateVO template = new TemplateVO();
        template.setMetrics(List.of(
                metric(101L, "专业能力", "业务达成", MetricTypeEnum.EVALUATION, new BigDecimal("60"), "A01"),
                metric(102L, "专业能力", "额外贡献", MetricTypeEnum.BONUS, null, "A02"),
                metric(103L, "通用能力", "出勤与培训", MetricTypeEnum.EVALUATION, new BigDecimal("40"), "A03", "A04")));
        when(templateService.detail(11L)).thenReturn(template);

        EmpMetricResult result = new EmpMetricResult();
        result.setMetricId(101L);
        result.setHitScore(new BigDecimal("60"));
        when(metricResultMapper.selectList(anyWrapper())).thenReturn(List.of(result));

        Map<String, EmpMetricValue> values = new LinkedHashMap<>();
        values.put("A01", value("A01", new BigDecimal("90"), null));
        values.put("A02", value("A02", null, "优秀"));
        values.put("A03", value("A03", null, "全勤"));
        values.put("A04", value("A04", new BigDecimal("5.50"), null));
        when(metricValueMapper.selectList(anyWrapper())).thenReturn(List.copyOf(values.values()));
        when(metricDictService.nameMap(anyCollection())).thenReturn(Map.of("A03", "出勤", "A04", "培训成绩"));

        AssessmentVO vo = service.assessment(DATA_ID);

        assertNotNull(vo);
        assertEquals("新员工试用期目标评估", vo.getTitle());
        assertEquals("已完成", vo.getCurrentNodeName());
        assertTrue(vo.getCompleted());
        assertEquals(new BigDecimal("88.50"), vo.getFinalScore());
        assertEquals(2, vo.getProjects().size());

        List<AssessmentMetricVO> first = vo.getProjects().get(0).getMetrics();
        assertEquals(2, first.size());
        assertEquals("90", first.get(0).getResultText());
        assertEquals(new BigDecimal("60"), first.get(0).getScore());
        // 加分项无权重，不参与项目权重合计
        assertEquals(new BigDecimal("60"), vo.getProjects().get(0).getWeight());
        assertEquals("优秀", first.get(1).getResultText());

        AssessmentMetricVO multi = vo.getProjects().get(1).getMetrics().get(0);
        assertEquals("出勤：全勤；培训成绩：5.5", multi.getResultText());
        assertEquals(new BigDecimal("40"), vo.getProjects().get(1).getWeight());
    }

    @Test
    @DisplayName("无值或未引用考核数据时完成结果为空占位")
    void assessment_noValue_showsDash() {
        Employee employee = employee(SchemeTypeEnum.PROBATION);
        when(employeeService.getOne(anyWrapper())).thenReturn(employee);
        when(nodeService.list(anyWrapper())).thenReturn(List.of(node(NodeTypeEnum.TARGET_CONFIRM,
                NodeStatusEnum.IN_PROGRESS)));
        when(empItemService.getOne(anyWrapper())).thenReturn(assessmentItem(ItemStatusEnum.IN_PROGRESS));

        TemplateVO template = new TemplateVO();
        template.setMetrics(List.of(metric(101L, "专业能力", "业务达成", MetricTypeEnum.EVALUATION,
                new BigDecimal("100"), "A01")));
        when(templateService.detail(11L)).thenReturn(template);

        AssessmentVO vo = service.assessment(DATA_ID);

        assertEquals("—", vo.getProjects().get(0).getMetrics().get(0).getResultText());
        assertNull(vo.getProjects().get(0).getMetrics().get(0).getScore());
    }

    /**
     * 构造员工
     *
     * @param type 方案类型
     * @return 员工
     */
    private Employee employee(SchemeTypeEnum type) {
        Employee employee = new Employee();
        employee.setDataId(DATA_ID);
        employee.setEmpId(EMP_ID);
        employee.setEmpName("张三");
        employee.setSchemeId(1L);
        employee.setSchemeType(type.getCode());
        employee.setProbationStatus(1);
        employee.setFlowStatus(1);
        employee.setAssessmentStatus(3);
        employee.setExpectedRegularDate(LocalDate.of(2027, 2, 28));
        return employee;
    }

    /**
     * 构造评估事项
     *
     * @param status 事项状态
     * @return 事项
     */
    private EmpItem assessmentItem(ItemStatusEnum status) {
        EmpItem item = new EmpItem();
        item.setId(7001L);
        item.setDataId(DATA_ID);
        item.setItemType(ItemTypeEnum.ASSESSMENT.getCode());
        item.setItemStatus(status.getCode());
        item.setTemplateId(11L);
        return item;
    }

    /**
     * 构造环节
     *
     * @param type   环节类型
     * @param status 状态
     * @return 环节
     */
    private EmpNode node(NodeTypeEnum type, NodeStatusEnum status) {
        EmpNode node = new EmpNode();
        node.setId(type == NodeTypeEnum.TARGET_CONFIRM ? 9001L : 9002L);
        node.setDataId(DATA_ID);
        node.setItemId(7001L);
        node.setNodeType(type.getCode());
        node.setStatus(status.getCode());
        node.setExecutorId(EMP_ID);
        node.setExecutorName("张三");
        node.setStartDate(LocalDate.now().minusDays(10));
        node.setEndDate(LocalDate.now().plusDays(10));
        return node;
    }

    /**
     * 构造模板指标
     *
     * @param metricId 指标版本行id
     * @param category 分类名称
     * @param name     指标名称
     * @param type     指标类型
     * @param weight   权重
     * @param codes    条件引用的考核数据编码
     * @return 模板指标
     */
    private TemplateMetricVO metric(Long metricId, String category, String name, MetricTypeEnum type,
                                    BigDecimal weight, String... codes) {
        TemplateMetricVO metric = new TemplateMetricVO();
        metric.setMetricId(metricId);
        metric.setCategoryName(category);
        metric.setMetricName(name);
        metric.setMetricType(type);
        metric.setMetricTypeName(type.getDesc());
        metric.setMetricDesc(name + "说明");
        metric.setStandardText("【" + (weight == null ? 0 : weight.intValue()) + "分】标准");
        metric.setWeight(weight);
        MetricRuleVO rule = new MetricRuleVO();
        rule.setConds(java.util.Arrays.stream(codes).map(code -> {
            MetricCondVO cond = new MetricCondVO();
            cond.setMetricCode(code);
            return cond;
        }).toList());
        metric.setRules(List.of(rule));
        return metric;
    }

    /**
     * 构造考核数据值
     *
     * @param code 编码
     * @param num  数值
     * @param text 文本
     * @return 考核数据值
     */
    private EmpMetricValue value(String code, BigDecimal num, String text) {
        EmpMetricValue value = new EmpMetricValue();
        value.setMetricCode(code);
        value.setNumValue(num);
        value.setTextValue(text);
        value.setHasValue(1);
        return value;
    }

    /**
     * 匹配任意条件构造器
     *
     * @return 条件构造器匹配器
     */
    @SuppressWarnings("unchecked")
    private <T> Wrapper<T> anyWrapper() {
        return any(Wrapper.class);
    }
}
