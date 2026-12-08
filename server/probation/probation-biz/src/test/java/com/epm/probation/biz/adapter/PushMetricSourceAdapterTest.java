package com.epm.probation.biz.adapter;

import com.epm.probation.api.dto.MetricFetchValue;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.MetricDict;
import com.epm.probation.api.entity.MetricPush;
import com.epm.probation.biz.mapper.MetricPushMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 参才推送取数适配器测试
 */
class PushMetricSourceAdapterTest {

    private MetricPushMapper pushMapper;

    private PushMetricSourceAdapter adapter;

    private Employee employee;

    private MetricDict dict;

    @BeforeEach
    void setUp() {
        pushMapper = Mockito.mock(MetricPushMapper.class);
        adapter = new PushMetricSourceAdapter(pushMapper);
        employee = new Employee();
        employee.setEmpId("E10086");
        dict = new MetricDict();
        dict.setMetricCode("SALES_AMT");
    }

    @Test
    @DisplayName("已推送的指标编码才由本适配器负责")
    void supports_onlyPushedCodes() {
        when(pushMapper.selectMetricCodes()).thenReturn(List.of("SALES_AMT"));

        assertTrue(adapter.supports(dict));

        MetricDict other = new MetricDict();
        other.setMetricCode("ATTEND_RATE");
        assertFalse(adapter.supports(other));
    }

    @Test
    @DisplayName("数值推送返回数值与业务期")
    void fetch_numericValue() {
        MetricPush push = push(new BigDecimal("128.5"), null, 0);
        when(pushMapper.selectOne(any())).thenReturn(push);

        MetricFetchValue value = adapter.fetch(employee, dict);

        assertTrue(value.present());
        assertEquals(0, new BigDecimal("128.5").compareTo(value.numValue()));
        assertEquals("2026-11-22", value.dataPeriod());
    }

    @Test
    @DisplayName("剔除名单返回不考核文本值，且 excluded 判定为真")
    void fetch_excluded_returnsNotAssessed() {
        MetricPush push = push(null, null, 1);
        when(pushMapper.selectOne(any())).thenReturn(push);

        MetricFetchValue value = adapter.fetch(employee, dict);

        assertTrue(value.present());
        assertEquals("不考核", value.textValue());
        assertTrue(adapter.excluded(employee, dict));
    }

    @Test
    @DisplayName("无推送记录返回未取到，保留原值")
    void fetch_absent() {
        when(pushMapper.selectOne(any())).thenReturn(null);

        MetricFetchValue value = adapter.fetch(employee, dict);

        assertFalse(value.present());
        assertFalse(adapter.excluded(employee, dict));
    }

    private MetricPush push(BigDecimal num, String text, int excluded) {
        MetricPush push = new MetricPush();
        push.setEmpId("E10086");
        push.setMetricCode("SALES_AMT");
        push.setNumValue(num);
        push.setTextValue(text);
        push.setExcluded(excluded);
        push.setBizDate(LocalDate.of(2026, 11, 22));
        return push;
    }
}
