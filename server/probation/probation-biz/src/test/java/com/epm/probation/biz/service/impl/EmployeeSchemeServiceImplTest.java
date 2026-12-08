package com.epm.probation.biz.service.impl;

import com.epm.probation.api.dto.SchemeMatchCandidate;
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
import com.epm.probation.api.enums.NavigatorTypeEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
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
import com.epm.probation.biz.mapper.EmpAiSummaryMapper;
import com.epm.probation.biz.mapper.EmpAssessmentMapper;
import com.epm.probation.biz.mapper.EmpConfigRefMapper;
import com.epm.probation.biz.mapper.EmpItemMapper;
import com.epm.probation.biz.mapper.EmpKeyMetricMapper;
import com.epm.probation.biz.mapper.EmpMetricResultMapper;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.mapper.EmpStandardStateMapper;
import com.epm.probation.biz.mapper.NodeRecordMapper;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IHrbpNoticeService;
import com.epm.probation.biz.service.IMetricService;
import com.epm.probation.biz.service.IOrgService;
import com.epm.probation.biz.service.ISchemeService;
import com.epm.probation.biz.service.ITemplateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 方案匹配与固化测试
 *
 * <p>固化产物多且都是「漏写不报错、只是页面少一块」，所以断言要落到每张表的写入次数，
 * 不能只看 employee 有没有被更新。
 */
class EmployeeSchemeServiceImplTest {

    private final IEmployeeService employeeService = mock(IEmployeeService.class);

    private final ISchemeService schemeService = mock(ISchemeService.class);

    private final ITemplateService templateService = mock(ITemplateService.class);

    private final IMetricService metricService = mock(IMetricService.class);

    private final IOrgService orgService = mock(IOrgService.class);

    private final EmpConfigRefMapper configRefMapper = mock(EmpConfigRefMapper.class);

    private final EmpItemMapper itemMapper = mock(EmpItemMapper.class);

    private final EmpNodeMapper nodeMapper = mock(EmpNodeMapper.class);

    private final EmpMetricResultMapper metricResultMapper = mock(EmpMetricResultMapper.class);

    private final EmpStandardStateMapper standardStateMapper = mock(EmpStandardStateMapper.class);

    private final EmpKeyMetricMapper keyMetricMapper = mock(EmpKeyMetricMapper.class);

    private final NodeRecordMapper nodeRecordMapper = mock(NodeRecordMapper.class);

    private final EmpAiSummaryMapper aiSummaryMapper = mock(EmpAiSummaryMapper.class);

    private final EmpAssessmentMapper assessmentMapper = mock(EmpAssessmentMapper.class);

    private final IHrbpNoticeService hrbpNoticeService = mock(IHrbpNoticeService.class);

    private final EmployeeSchemeServiceImpl service = new EmployeeSchemeServiceImpl(
            employeeService, hrbpNoticeService, schemeService, templateService, metricService, orgService,
            configRefMapper, itemMapper, nodeMapper, metricResultMapper, standardStateMapper, keyMetricMapper,
            nodeRecordMapper, aiSummaryMapper, assessmentMapper);

    @BeforeEach
    void setUp() {
        when(employeeService.updateWithVersion(any(Employee.class), any(Employee.class))).thenReturn(true);
        when(itemMapper.insert(any(EmpItem.class))).thenAnswer(invocation -> {
            EmpItem item = invocation.getArgument(0);
            item.setId(8001L);
            return 1;
        });
    }

    @Test
    @DisplayName("无候选方案时只标记匹配异常，不生成任何产物")
    void autoMatch_noCandidate_marksError() {
        when(schemeService.listMatchCandidates(SchemeTypeEnum.PROBATION)).thenReturn(List.of());

        service.autoMatch(employee());

        verify(employeeService).markMatchError("A001_E001");
        verify(employeeService, never()).updateWithVersion(any(Employee.class), any(Employee.class));
        verify(itemMapper, never()).insert(any(EmpItem.class));
    }

    @Test
    @DisplayName("命中方案时按顺序固化钉版本、事项、两个环节、得分位、标准位与关键数据")
    void autoMatch_hit_freezesAllArtifacts() {
        stubHit();
        when(metricService.listRules(anyCollection())).thenReturn(List.of(rule(500L)));
        when(metricService.listConds(anyCollection())).thenReturn(List.of(cond("M03")));

        service.autoMatch(employee());

        // 1 方案 + 1 模板 + 1 指标：一次批量写入，不逐条 insert
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<EmpConfigRef>> refCaptor = ArgumentCaptor.forClass(List.class);
        verify(configRefMapper).insertBatch(refCaptor.capture());
        assertEquals(3, refCaptor.getValue().size());
        verify(itemMapper).insert(any(EmpItem.class));
        verify(nodeMapper, times(2)).insert(any(EmpNode.class));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<EmpMetricResult>> resultCaptor = ArgumentCaptor.forClass(List.class);
        verify(metricResultMapper).upsertBatch(resultCaptor.capture());
        assertEquals(1, resultCaptor.getValue().size());
        verify(standardStateMapper).insert(any(EmpStandardState.class));

        ArgumentCaptor<EmpNode> nodeCaptor = ArgumentCaptor.forClass(EmpNode.class);
        verify(nodeMapper, times(2)).insert(nodeCaptor.capture());
        List<EmpNode> nodes = nodeCaptor.getAllValues();
        assertEquals(NodeTypeEnum.TARGET_CONFIRM.getCode(), nodes.get(0).getNodeType());
        assertEquals("E10010", nodes.get(0).getExecutorId());
        assertEquals(NodeTypeEnum.RESULT_CONFIRM.getCode(), nodes.get(1).getNodeType());
        assertEquals("E10086", nodes.get(1).getExecutorId());
    }

    @Test
    @DisplayName("关键数据按标准→指标→传值去重，同一编码的来源位叠加")
    void autoMatch_keyMetricsDedupAndMerge() {
        stubHit();
        // 规则条件与标准条件引用同一条数据 M01，来源位应合并为 1|2=3
        when(metricService.listRules(anyCollection())).thenReturn(List.of(rule(500L)));
        when(metricService.listConds(anyCollection())).thenReturn(List.of(cond("M01"), cond("M03")));

        service.autoMatch(employee());

        ArgumentCaptor<EmpKeyMetric> captor = ArgumentCaptor.forClass(EmpKeyMetric.class);
        verify(keyMetricMapper, times(3)).insert(captor.capture());
        List<EmpKeyMetric> metrics = captor.getAllValues();
        assertEquals("M01", metrics.get(0).getMetricCode());
        assertEquals("3", metrics.get(0).getSourceTypes());
        assertEquals("M03", metrics.get(1).getMetricCode());
        assertEquals("1", metrics.get(1).getSourceTypes());
        assertEquals("M02", metrics.get(2).getMetricCode());
        assertEquals("4", metrics.get(2).getSourceTypes());
        assertEquals(1, metrics.get(0).getSortNo());
        assertEquals(3, metrics.get(2).getSortNo());
    }

    @Test
    @DisplayName("未启用评估时不生成事项、环节与得分位")
    void autoMatch_assessDisabled_skipsItemAndNodes() {
        SchemeVO scheme = scheme();
        scheme.setAssessEnabled(0);
        scheme.setTemplateId(null);
        when(schemeService.listMatchCandidates(SchemeTypeEnum.PROBATION)).thenReturn(List.of(candidate()));
        when(orgService.listByDeptIds(any())).thenReturn(List.of(org()));
        when(schemeService.detail(100L)).thenReturn(scheme);

        service.autoMatch(employee());

        verify(itemMapper, never()).insert(any(EmpItem.class));
        verify(nodeMapper, never()).insert(any(EmpNode.class));
        verify(metricResultMapper, never()).insert(any(EmpMetricResult.class));
        // 标准位仍然要生成：标准与是否启用评估无关
        verify(standardStateMapper).insert(any(EmpStandardState.class));
    }

    /**
     * 打桩一次完整命中
     */
    private void stubHit() {
        when(schemeService.listMatchCandidates(SchemeTypeEnum.PROBATION)).thenReturn(List.of(candidate()));
        when(orgService.listByDeptIds(any())).thenReturn(List.of(org()));
        when(schemeService.detail(100L)).thenReturn(scheme());
        when(templateService.detail(200L)).thenReturn(template());
    }

    /**
     * 构造员工
     *
     * @return 员工
     */
    private Employee employee() {
        Employee employee = new Employee();
        employee.setId(7001L);
        employee.setDataId("A001_E001");
        employee.setEmpId("E10086");
        employee.setEmpName("张三");
        employee.setStartDate(LocalDate.now().minusDays(10));
        employee.setProbationEndDate(LocalDate.now().plusDays(80));
        employee.setDeptPath("/1/D01/");
        employee.setDeptCategory("门店");
        employee.setPositionId("P0301");
        employee.setJobLevel("L3");
        employee.setAdminStaffType("非行政人员");
        employee.setPostStatus("试用期员工");
        employee.setLeaderId("E10010");
        employee.setLeaderName("李四");
        employee.setVersion(0);
        return employee;
    }

    /**
     * 构造候选方案
     *
     * @return 候选
     */
    private SchemeMatchCandidate candidate() {
        SchemeScopeVO scope = new SchemeScopeVO();
        scope.setScopeType(ScopeTypeEnum.DEPT);
        scope.setValues(List.of("D01"));
        SchemeMatchCandidate candidate = new SchemeMatchCandidate();
        candidate.setSchemeId(100L);
        candidate.setSchemeType(SchemeTypeEnum.PROBATION);
        candidate.setScopes(List.of(scope));
        return candidate;
    }

    /**
     * 构造组织
     *
     * @return 组织
     */
    private Org org() {
        Org org = new Org();
        org.setDeptId("D01");
        org.setDeptPath("/1/D01/");
        return org;
    }

    /**
     * 构造方案详情
     *
     * @return 方案
     */
    private SchemeVO scheme() {
        SchemeNodeTimeVO target = new SchemeNodeTimeVO();
        target.setNodeType(NodeTypeEnum.TARGET_CONFIRM);
        target.setOffsetBase(1);
        target.setStartOffset(1);
        target.setEndOffset(7);
        SchemeNodeTimeVO result = new SchemeNodeTimeVO();
        result.setNodeType(NodeTypeEnum.RESULT_CONFIRM);
        result.setOffsetBase(2);
        result.setStartOffset(30);
        result.setEndOffset(10);

        SchemeStandardCondVO cond = new SchemeStandardCondVO();
        cond.setMetricCode("M01");
        SchemeStandardVO standard = new SchemeStandardVO();
        standard.setId(300L);
        standard.setSeqNo(1);
        standard.setConds(List.of(cond));

        SchemeValueMapVO valueMap = new SchemeValueMapVO();
        valueMap.setMetricCode("M02");

        SchemeVO scheme = new SchemeVO();
        scheme.setId(100L);
        scheme.setConfigKey("FA001");
        scheme.setVersion(1);
        scheme.setSchemeType(SchemeTypeEnum.PROBATION);
        scheme.setApplyDays(7);
        scheme.setAssessEnabled(1);
        scheme.setTemplateId(200L);
        scheme.setAiEvalEnabled(0);
        scheme.setNavigatorType(NavigatorTypeEnum.DIRECT_LEADER);
        scheme.setNodeTimes(List.of(target, result));
        scheme.setStandards(List.of(standard));
        scheme.setValueMaps(List.of(valueMap));
        return scheme;
    }

    /**
     * 构造模板详情
     *
     * @return 模板
     */
    private TemplateVO template() {
        TemplateMetricVO metric = new TemplateMetricVO();
        metric.setMetricId(400L);
        metric.setMetricConfigKey("ZB001");
        metric.setMetricVersion(1);
        metric.setSortNo(1);
        TemplateVO template = new TemplateVO();
        template.setId(200L);
        template.setConfigKey("MB001");
        template.setVersion(1);
        template.setMetrics(List.of(metric));
        return template;
    }

    /**
     * 构造计分规则
     *
     * @param id 规则主键
     * @return 规则
     */
    private MetricScoreRule rule(Long id) {
        MetricScoreRule rule = new MetricScoreRule();
        rule.setId(id);
        return rule;
    }

    /**
     * 构造规则条件
     *
     * @param metricCode 考核数据编码
     * @return 条件
     */
    private MetricScoreCond cond(String metricCode) {
        MetricScoreCond cond = new MetricScoreCond();
        cond.setMetricCode(metricCode);
        return cond;
    }
}
