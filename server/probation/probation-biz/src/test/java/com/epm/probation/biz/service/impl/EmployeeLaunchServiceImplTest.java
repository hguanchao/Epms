package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.epm.probation.api.dto.FlowLaunchRequest;
import com.epm.probation.api.dto.FlowLaunchResult;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.FlowStatusEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.vo.SchemeVO;
import com.epm.probation.api.vo.SchemeValueMapVO;
import com.epm.probation.biz.adapter.IFlowLaunchGateway;
import com.epm.probation.biz.service.IAiSummaryService;
import com.epm.probation.biz.service.IHrbpNoticeService;
import com.epm.probation.biz.service.IAssessmentService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IEmployeeVerificationService;
import com.epm.probation.biz.service.ISchemeService;
import com.epm.probation.biz.service.IStandardStateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 转正发起服务单测
 */
class EmployeeLaunchServiceImplTest {

    private static final String DATA_ID = "A001_E10086";

    private final IEmployeeService employeeService = mock(IEmployeeService.class);
    private final ISchemeService schemeService = mock(ISchemeService.class);
    private final IEmployeeVerificationService verificationService = mock(IEmployeeVerificationService.class);
    private final IAssessmentService assessmentService = mock(IAssessmentService.class);
    private final IStandardStateService standardStateService = mock(IStandardStateService.class);
    private final IFlowLaunchGateway flowGateway = mock(IFlowLaunchGateway.class);

    private final IAiSummaryService aiSummaryService = mock(IAiSummaryService.class);

    private final IHrbpNoticeService hrbpNoticeService = mock(IHrbpNoticeService.class);

    private final EmployeeLaunchServiceImpl service = new EmployeeLaunchServiceImpl(
            employeeService, schemeService, verificationService, assessmentService,
            standardStateService, aiSummaryService, flowGateway, hrbpNoticeService);

    private Employee employee;

    @BeforeEach
    void setUp() {
        employee = new Employee();
        employee.setDataId(DATA_ID);
        employee.setEmpId("E10086");
        employee.setHrbpId("E20001");
        employee.setSchemeId(1001L);
        employee.setFlowStatus(FlowStatusEnum.PENDING_LAUNCH.getCode());
        employee.setProbationStatus(ProbationStatusEnum.PROBATION.getCode());
        employee.setApplyDate(LocalDate.now().minusDays(1));
        employee.setExpectedRegularDate(LocalDate.now().plusMonths(3));

        when(employeeService.getOne(anyWrapper())).thenReturn(employee);
        when(verificationService.blockMessage(DATA_ID)).thenReturn(null);
        when(schemeService.detail(1001L)).thenReturn(scheme());
        when(assessmentService.values(DATA_ID)).thenReturn(List.of(value()));
        when(flowGateway.launch(any())).thenReturn(FlowLaunchResult.ok("B1", "C1"));
    }

    @Test
    @DisplayName("前置条件不满足时不发起且不写数据")
    void launch_notEligible_noWrite() {
        employee.setApplyDate(LocalDate.now().plusDays(1));

        assertNull(service.launch(DATA_ID, false));

        verify(flowGateway, never()).launch(any());
    }

    @Test
    @DisplayName("完整性校验异常时置发起失败并阻断")
    void launch_verifyBlocked_marksFailed() {
        when(verificationService.blockMessage(DATA_ID)).thenReturn("请先完善试用期评估考核数据");

        FlowLaunchResult result = service.launch(DATA_ID, false);

        assertNotNull(result);
        assertFalse(result.success());
        verify(employeeService).markLaunchFailed(DATA_ID);
        verify(flowGateway, never()).launch(any());
    }

    @Test
    @DisplayName("发起成功留存单据并写AI评估结果")
    void launch_success_savesBillAndAiResult() {
        FlowLaunchResult result = service.launch(DATA_ID, false);

        assertTrue(result.success());
        verify(employeeService).markLaunchSuccess(DATA_ID, "B1", "C1");
        verify(employeeService).markAiResult(eq(DATA_ID), eq(AiResultEnum.NOT_REQUIRED.getCode()));
        verify(standardStateService).replace(eq(DATA_ID), any());
    }

    @Test
    @DisplayName("网关失败时置发起失败")
    void launch_gatewayFails_marksFailed() {
        when(flowGateway.launch(any())).thenReturn(FlowLaunchResult.fail("基座不可用"));

        FlowLaunchResult result = service.launch(DATA_ID, false);

        assertFalse(result.success());
        verify(employeeService).markLaunchFailed(DATA_ID);
        verify(employeeService, never()).markLaunchSuccess(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("网关抛异常也转为业务失败，不向上抛")
    void launch_gatewayThrows_markFailed() {
        when(flowGateway.launch(any())).thenThrow(new RuntimeException("boom"));

        FlowLaunchResult result = service.launch(DATA_ID, false);

        assertFalse(result.success());
        verify(employeeService).markLaunchFailed(DATA_ID);
    }

    @Test
    @DisplayName("实习生方案走实习生通过考核期流程类型")
    void launch_intern_usesInternFlowType() {
        SchemeVO internScheme = scheme();
        internScheme.setSchemeType(SchemeTypeEnum.INTERN);
        when(schemeService.detail(1001L)).thenReturn(internScheme);

        service.launch(DATA_ID, false);

        ArgumentCaptor<FlowLaunchRequest> captor = ArgumentCaptor.forClass(FlowLaunchRequest.class);
        verify(flowGateway).launch(captor.capture());
        assertEquals(2, captor.getValue().getFlowType());
    }

    @Test
    @DisplayName("关键数据按基座字段标识组装，缺失字段留空")
    void launch_buildsKeyValueData() {
        FlowLaunchResult result = service.launch(DATA_ID, false);

        assertTrue(result.success());
        ArgumentCaptor<FlowLaunchRequest> captor = ArgumentCaptor.forClass(FlowLaunchRequest.class);
        verify(flowGateway).launch(captor.capture());
        FlowLaunchRequest request = captor.getValue();
        assertEquals("92.00", request.getKeyData().get("probation_score"));
        assertEquals("", request.getKeyData().get("missing_field"));
        assertEquals(List.of("missing_field"), request.getMissingFields());
        assertEquals("E20001", request.getInitiatorId());
    }

    @Test
    @DisplayName("设评估事项时发起前强制汇算")
    void launch_assessEnabled_recalculates() {
        SchemeVO scheme = scheme();
        scheme.setAssessEnabled(1);
        when(schemeService.detail(1001L)).thenReturn(scheme);

        service.launch(DATA_ID, false);

        verify(assessmentService).calculate(eq(DATA_ID), anyInt());
    }

    /**
     * 方案
     *
     * @return 方案详情
     */
    private SchemeVO scheme() {
        SchemeVO scheme = new SchemeVO();
        scheme.setId(1001L);
        scheme.setSchemeType(SchemeTypeEnum.PROBATION);
        scheme.setAssessEnabled(0);
        scheme.setAiEvalEnabled(0);
        SchemeValueMapVO present = new SchemeValueMapVO();
        present.setMetricCode("score");
        present.setBaseFieldKey("probation_score");
        SchemeValueMapVO missing = new SchemeValueMapVO();
        missing.setMetricCode("other");
        missing.setBaseFieldKey("missing_field");
        scheme.setValueMaps(List.of(present, missing));
        return scheme;
    }

    private EmpMetricValue value() {
        EmpMetricValue value = new EmpMetricValue();
        value.setMetricCode("score");
        value.setNumValue(new BigDecimal("92.00"));
        value.setHasValue(1);
        return value;
    }

    @SuppressWarnings("unchecked")
    private Wrapper<Employee> anyWrapper() {
        return any(Wrapper.class);
    }
}
