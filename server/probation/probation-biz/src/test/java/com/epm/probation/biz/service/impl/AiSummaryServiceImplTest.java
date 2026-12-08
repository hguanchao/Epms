package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.epm.probation.api.dto.ai.AiCallResult;
import com.epm.probation.api.entity.EmpAiSummary;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AiFailReasonEnum;
import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.AiSummaryStatusEnum;
import com.epm.probation.biz.adapter.IAiSummaryGateway;
import com.epm.probation.biz.config.AiProperties;
import com.epm.probation.biz.mapper.EmpAiSummaryMapper;
import com.epm.probation.biz.mapper.EmpAssessmentMapper;
import com.epm.probation.biz.mapper.EmpItemMapper;
import com.epm.probation.biz.mapper.EmpKeyMetricMapper;
import com.epm.probation.biz.mapper.EmpMetricResultMapper;
import com.epm.probation.biz.mapper.EmpStandardStateMapper;
import com.epm.probation.biz.service.IAssessmentService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IMetricDictService;
import com.epm.probation.biz.service.ISchemeService;
import com.epm.probation.biz.service.ITemplateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI 总结服务单测
 */
class AiSummaryServiceImplTest {

    private static final String DATA_ID = "A001_E10086";

    private final IEmployeeService employeeService = mock(IEmployeeService.class);
    private final ISchemeService schemeService = mock(ISchemeService.class);
    private final ITemplateService templateService = mock(ITemplateService.class);
    private final IAssessmentService assessmentService = mock(IAssessmentService.class);
    private final IMetricDictService metricDictService = mock(IMetricDictService.class);
    private final IAiSummaryGateway gateway = mock(IAiSummaryGateway.class);
    private final EmpAiSummaryMapper summaryMapper = mock(EmpAiSummaryMapper.class);
    private final EmpAssessmentMapper assessmentMapper = mock(EmpAssessmentMapper.class);
    private final EmpItemMapper itemMapper = mock(EmpItemMapper.class);
    private final EmpKeyMetricMapper keyMetricMapper = mock(EmpKeyMetricMapper.class);
    private final EmpMetricResultMapper metricResultMapper = mock(EmpMetricResultMapper.class);
    private final EmpStandardStateMapper standardStateMapper = mock(EmpStandardStateMapper.class);

    private final AiProperties properties = new AiProperties();

    private AiSummaryServiceImpl service;

    private Employee employee;

    @BeforeEach
    void setUp() {
        service = new AiSummaryServiceImpl(employeeService, schemeService, templateService,
                assessmentService, metricDictService, gateway, properties, summaryMapper,
                assessmentMapper, itemMapper, keyMetricMapper, metricResultMapper, standardStateMapper);
        employee = new Employee();
        employee.setDataId(DATA_ID);
        employee.setEmpName("张三");
        employee.setAiResult(AiResultEnum.PASSED.getCode());
        employee.setSchemeId(1001L);
        when(employeeService.getOne(anyWrapper())).thenReturn(employee);
    }

    @Test
    @DisplayName("员工不存在时返回null不落库")
    void summarize_noEmployee_returnsNull() {
        when(employeeService.getOne(anyWrapper())).thenReturn(null);

        assertNull(service.summarize(DATA_ID));

        verify(summaryMapper, never()).upsert(any());
    }

    @Test
    @DisplayName("配置关闭时写不涉及且不调模型")
    void summarize_disabled_marksNotRequired() {
        properties.setEnabled(false);

        assertNull(service.summarize(DATA_ID));

        verify(gateway, never()).summarize(anyString(), anyString());
        verify(employeeService).markAiSummary(DATA_ID, AiSummaryStatusEnum.NOT_REQUIRED.getCode(), null);
    }

    @Test
    @DisplayName("AI结果为不涉及时不调模型")
    void summarize_notRequired_skipsModel() {
        properties.setEnabled(true);
        employee.setAiResult(AiResultEnum.NOT_REQUIRED.getCode());

        assertNull(service.summarize(DATA_ID));

        verify(gateway, never()).summarize(anyString(), anyString());
    }

    @Test
    @DisplayName("网关失败时走规则兜底并落总结失败")
    void summarize_gatewayFails_usesFallback() {
        properties.setEnabled(true);
        when(gateway.summarize(anyString(), anyString()))
                .thenReturn(AiCallResult.fail(AiFailReasonEnum.MODEL_UNAVAILABLE.getCode(), "不可用"));

        String text = service.summarize(DATA_ID);

        assertTrue(text.contains("综合评价"));
        ArgumentCaptor<EmpAiSummary> captor = ArgumentCaptor.forClass(EmpAiSummary.class);
        verify(summaryMapper).upsert(captor.capture());
        assertTrue(AiSummaryStatusEnum.FAILED.getCode().equals(captor.getValue().getSummaryStatus()));
        assertTrue(captor.getValue().getFailReason() != null);
        assertTrue(Integer.valueOf(2).equals(captor.getValue().getContentSource()));
    }

    @Test
    @DisplayName("网关抛异常也走兜底，不影响调用方")
    void summarize_gatewayThrows_usesFallback() {
        properties.setEnabled(true);
        when(gateway.summarize(anyString(), anyString())).thenThrow(new RuntimeException("boom"));

        String text = service.summarize(DATA_ID);

        assertTrue(text.contains("综合评价"));
        verify(employeeService).markAiSummary(eq(DATA_ID), anyInt(), any());
    }

    @SuppressWarnings("unchecked")
    private Wrapper<Employee> anyWrapper() {
        return any(Wrapper.class);
    }
}
