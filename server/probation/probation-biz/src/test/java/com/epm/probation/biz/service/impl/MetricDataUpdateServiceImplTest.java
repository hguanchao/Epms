package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.epm.probation.api.dto.MetricFetchValue;
import com.epm.probation.api.entity.EmpKeyMetric;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.MetricDict;
import com.epm.probation.biz.adapter.IMetricSourceAdapter;
import com.epm.probation.biz.mapper.EmpKeyMetricMapper;
import com.epm.probation.biz.mapper.EmpMetricValueMapper;
import com.epm.probation.biz.service.IMetricDictService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 考核数据更新测试
 *
 * <p>最关键的一条：上游当日未返回时不写，返回空值时写 has_value=0。
 * 两者混起来会让完整性校验大面积误报。
 */
class MetricDataUpdateServiceImplTest {

    private static final String DATA_ID = "A001_E10086";

    private final EmpKeyMetricMapper keyMetricMapper = mock(EmpKeyMetricMapper.class);

    private final IMetricDictService dictService = mock(IMetricDictService.class);

    private final EmpMetricValueMapper valueMapper = mock(EmpMetricValueMapper.class);

    private final IMetricSourceAdapter adapter = mock(IMetricSourceAdapter.class);

    private final ObjectProvider<IMetricSourceAdapter> provider = mock(ObjectProvider.class);

    private final MetricDataUpdateServiceImpl service = new MetricDataUpdateServiceImpl(
            keyMetricMapper, dictService, valueMapper, provider);

    private Employee employee;

    @BeforeEach
    void setUp() {
        employee = new Employee();
        employee.setId(1L);
        employee.setDataId(DATA_ID);
        employee.setEmpId("E10086");

        when(keyMetricMapper.selectList(anyWrapper())).thenReturn(List.of(keyMetric("A01", "2")));
        when(dictService.listByCodes(anyCollection())).thenReturn(List.of(dict("A01")));
        when(provider.orderedStream()).thenAnswer(invocation -> Stream.of(adapter));
        when(adapter.supports(any(MetricDict.class))).thenReturn(true);
        when(valueMapper.upsertBatch(anyList())).thenAnswer(invocation ->
                ((List<?>) invocation.getArgument(0)).size());
    }

    @Test
    @DisplayName("上游当日未返回时保留原值，不写任何行")
    void update_adapterAbsent_skipsWrite() {
        when(adapter.fetch(any(), any())).thenReturn(MetricFetchValue.absent());

        assertEquals(0, service.update(List.of(employee)));

        verify(valueMapper, never()).upsertBatch(anyList());
    }

    @Test
    @DisplayName("取到数值时按同步来源写入并置有值")
    void update_numericFetched_writesHasValue() {
        when(adapter.fetch(any(), any())).thenReturn(MetricFetchValue.num(new BigDecimal("90"), "2026-11"));

        assertEquals(1, service.update(List.of(employee)));

        EmpMetricValue row = capturedRow();
        assertEquals(DATA_ID, row.getDataId());
        assertEquals("A01", row.getMetricCode());
        assertEquals(new BigDecimal("90"), row.getNumValue());
        assertEquals(1, row.getHasValue());
        assertEquals(1, row.getValueSource());
        assertEquals("2026-11", row.getDataPeriod());
    }

    @Test
    @DisplayName("上游明确返回空值时写 has_value=0 覆盖旧值")
    void update_explicitEmpty_writesHasValueZero() {
        when(adapter.fetch(any(), any())).thenReturn(MetricFetchValue.empty("2026-11"));

        assertEquals(1, service.update(List.of(employee)));

        EmpMetricValue row = capturedRow();
        assertEquals(0, row.getHasValue());
        assertNull(row.getNumValue());
        assertNull(row.getTextValue());
    }

    @Test
    @DisplayName("命中剔除名单写不考核，且视为有值")
    void update_excluded_writesNoAssessment() {
        when(adapter.excluded(any(), any())).thenReturn(true);

        assertEquals(1, service.update(List.of(employee)));

        assertEquals("不考核", capturedRow().getTextValue());
        assertEquals(1, capturedRow().getHasValue());
        verify(adapter, never()).fetch(any(), any());
    }

    @Test
    @DisplayName("已出分且被指标引用的数据冻结，不取数不写入")
    void update_frozenByMetric_skips() {
        employee.setFinalScore(new BigDecimal("85.00"));
        when(keyMetricMapper.selectList(anyWrapper())).thenReturn(List.of(keyMetric("A01", "1")));

        assertEquals(0, service.update(List.of(employee)));

        verify(adapter, never()).fetch(any(), any());
        verify(valueMapper, never()).upsertBatch(anyList());
    }

    @Test
    @DisplayName("出分后仅被标准引用的数据仍更新")
    void update_standardOnlyAfterScore_stillWrites() {
        employee.setFinalScore(new BigDecimal("85.00"));
        when(adapter.fetch(any(), any())).thenReturn(MetricFetchValue.text("按时完成", "2026-11"));

        assertEquals(1, service.update(List.of(employee)));
        assertEquals("按时完成", capturedRow().getTextValue());
    }

    @Test
    @DisplayName("字典未导入时跳过取数，不因字典空而造数据")
    void update_missingDict_skips() {
        when(dictService.listByCodes(anyCollection())).thenReturn(List.of());

        assertEquals(0, service.update(List.of(employee)));

        verify(adapter, never()).fetch(any(), any());
        verify(valueMapper, never()).upsertBatch(anyList());
    }

    @Test
    @DisplayName("超过 500 行时分批写入")
    void update_moreThanBatchSize_flushesInChunks() {
        List<EmpKeyMetric> keys = new ArrayList<>();
        List<MetricDict> dicts = new ArrayList<>();
        IntStream.range(0, 501).forEach(index -> {
            String code = "A" + index;
            keys.add(keyMetric(code, "2"));
            dicts.add(dict(code));
        });
        when(keyMetricMapper.selectList(anyWrapper())).thenReturn(keys);
        when(dictService.listByCodes(anyCollection())).thenReturn(dicts);
        when(adapter.fetch(any(), any())).thenReturn(MetricFetchValue.num(BigDecimal.ONE, "2026-11"));

        assertEquals(501, service.update(List.of(employee)));

        ArgumentCaptor<List<EmpMetricValue>> captor = ArgumentCaptor.forClass(List.class);
        verify(valueMapper, times(2)).upsertBatch(captor.capture());
        assertEquals(500, captor.getAllValues().get(0).size());
        assertEquals(1, captor.getAllValues().get(1).size());
    }

    /**
     * 取捕获到的唯一写入行
     *
     * @return 考核数据行
     */
    private EmpMetricValue capturedRow() {
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<EmpMetricValue>> captor = ArgumentCaptor.forClass(List.class);
        verify(valueMapper).upsertBatch(captor.capture());
        return captor.getValue().get(0);
    }

    /**
     * 构造关键数据引用
     *
     * @param code        数据编码
     * @param sourceTypes 来源位
     * @return 关键数据引用
     */
    private EmpKeyMetric keyMetric(String code, String sourceTypes) {
        EmpKeyMetric keyMetric = new EmpKeyMetric();
        keyMetric.setDataId(DATA_ID);
        keyMetric.setMetricCode(code);
        keyMetric.setSourceTypes(sourceTypes);
        return keyMetric;
    }

    /**
     * 构造字典
     *
     * @param code 数据编码
     * @return 字典
     */
    private MetricDict dict(String code) {
        MetricDict dict = new MetricDict();
        dict.setMetricCode(code);
        dict.setMetricName(code);
        return dict;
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
