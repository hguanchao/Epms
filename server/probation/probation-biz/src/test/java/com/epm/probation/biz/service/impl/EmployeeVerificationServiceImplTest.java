package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.epm.probation.api.dto.VerifyOutcome;
import com.epm.probation.api.entity.EmpKeyMetric;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.VerifyStatusEnum;
import com.epm.probation.biz.mapper.EmpKeyMetricMapper;
import com.epm.probation.biz.mapper.EmpMetricValueMapper;
import com.epm.probation.biz.service.IEmployeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 完整性校验服务测试
 *
 * <p>按评估事项开关决定校验类别，结果写进同一个 verify_status，明细 JSON 要能定位到缺失编码。
 */
class EmployeeVerificationServiceImplTest {

    private static final String DATA_ID = "A001_E10086";

    private final IEmployeeService employeeService = mock(IEmployeeService.class);

    private final EmpKeyMetricMapper keyMetricMapper = mock(EmpKeyMetricMapper.class);

    private final EmpMetricValueMapper valueMapper = mock(EmpMetricValueMapper.class);

    private final EmployeeVerificationServiceImpl service = new EmployeeVerificationServiceImpl(
            employeeService, keyMetricMapper, valueMapper);

    private Employee employee;

    @BeforeEach
    void setUp() {
        employee = new Employee();
        employee.setDataId(DATA_ID);
        employee.setAssessRequired(1);
        when(employeeService.getOne(anyWrapper())).thenReturn(employee);
        when(keyMetricMapper.selectList(anyWrapper())).thenReturn(java.util.List.of(key("A01", "1")));
        when(valueMapper.selectList(anyWrapper())).thenReturn(java.util.List.of(value("A01", 1)));
    }

    @Test
    @DisplayName("全部有值时写正常状态与明细")
    void verify_allPresent_writesNormal() {
        VerifyOutcome outcome = service.verify(DATA_ID);

        assertEquals(VerifyStatusEnum.NORMAL, outcome.overall());
        ArgumentCaptor<String> detail = ArgumentCaptor.forClass(String.class);
        verify(employeeService).markVerified(anyString(), anyInt(), detail.capture());
        assertEquals("NORMAL", extractStatus(detail.getValue(), "metric"));
        assertEquals("NORMAL", extractStatus(detail.getValue(), "standard"));
    }

    @Test
    @DisplayName("指标数据缺失时写异常状态并在明细里列出编码")
    void verify_metricMissing_writesAbnormalWithDetail() {
        when(valueMapper.selectList(anyWrapper())).thenReturn(java.util.List.of(value("A01", 0)));

        VerifyOutcome outcome = service.verify(DATA_ID);

        assertEquals(VerifyStatusEnum.ABNORMAL, outcome.overall());
        ArgumentCaptor<String> detail = ArgumentCaptor.forClass(String.class);
        verify(employeeService).markVerified(anyString(), anyInt(), detail.capture());
        assertEquals("ABNORMAL", extractStatus(detail.getValue(), "metric"));
        assertTrueContains(detail.getValue(), "A01");
    }

    @Test
    @DisplayName("未设评估事项时指标类不参与校验")
    void verify_withoutAssessment_skipsMetric() {
        employee.setAssessRequired(0);
        when(valueMapper.selectList(anyWrapper())).thenReturn(java.util.List.of());

        VerifyOutcome outcome = service.verify(DATA_ID);

        assertNull(outcome.metric());
        assertEquals(VerifyStatusEnum.NORMAL, outcome.overall());
    }

    @Test
    @DisplayName("发起前阻断文案取校验结果")
    void blockMessage_abnormal_returnsTip() {
        when(valueMapper.selectList(anyWrapper())).thenReturn(java.util.List.of(value("A01", 0)));

        assertEquals("请先完善试用期评估考核数据", service.blockMessage(DATA_ID));
    }

    @Test
    @DisplayName("可发起时阻断文案为空")
    void blockMessage_normal_returnsNull() {
        assertNull(service.blockMessage(DATA_ID));
    }

    @Test
    @DisplayName("员工不存在时返回空结果，不写状态")
    void verify_noEmployee_returnsNull() {
        when(employeeService.getOne(anyWrapper())).thenReturn(null);

        assertNull(service.verify(DATA_ID));
        verify(employeeService, org.mockito.Mockito.never()).markVerified(anyString(), anyInt(), anyString());
    }

    @Test
    @DisplayName("重置写待验证")
    void reset_writesPending() {
        service.reset(DATA_ID);

        verify(employeeService).resetVerify(DATA_ID);
    }

    /**
     * 从明细 JSON 取状态文本
     *
     * @param json  明细
     * @param field 字段名
     * @return 状态文本
     */
    private String extractStatus(String json, String field) {
        int index = json.indexOf("\"" + field + "\":\"");
        int from = index + field.length() + 4;
        return json.substring(from, json.indexOf('"', from));
    }

    /**
     * 断言 JSON 含指定片段
     *
     * @param json     JSON
     * @param fragment 片段
     */
    private void assertTrueContains(String json, String fragment) {
        if (!json.contains(fragment)) {
            throw new AssertionError("明细缺少 " + fragment + "：" + json);
        }
    }

    /**
     * 构造关键数据引用
     *
     * @param code        编码
     * @param sourceTypes 来源位
     * @return 关键数据引用
     */
    private EmpKeyMetric key(String code, String sourceTypes) {
        EmpKeyMetric keyMetric = new EmpKeyMetric();
        keyMetric.setMetricCode(code);
        keyMetric.setSourceTypes(sourceTypes);
        return keyMetric;
    }

    /**
     * 构造考核数据
     *
     * @param code     编码
     * @param hasValue 有值标记
     * @return 考核数据
     */
    private EmpMetricValue value(String code, int hasValue) {
        EmpMetricValue value = new EmpMetricValue();
        value.setMetricCode(code);
        value.setHasValue(hasValue);
        value.setTextValue(hasValue == 1 ? "按时完成" : null);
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
