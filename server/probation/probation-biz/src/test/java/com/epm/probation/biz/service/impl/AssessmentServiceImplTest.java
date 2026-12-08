package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.epm.probation.api.dto.AssessmentCalculation;
import com.epm.probation.api.entity.EmpAssessment;
import com.epm.probation.api.entity.EmpItem;
import com.epm.probation.api.entity.EmpMetricResult;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.CalcSourceEnum;
import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.ItemTypeEnum;
import com.epm.probation.api.enums.MetricTypeEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;
import com.epm.probation.api.vo.MetricCondVO;
import com.epm.probation.api.vo.MetricRuleVO;
import com.epm.probation.api.vo.TemplateMetricVO;
import com.epm.probation.api.vo.TemplateVO;
import com.epm.probation.biz.mapper.EmpAssessmentMapper;
import com.epm.probation.biz.mapper.EmpMetricResultMapper;
import com.epm.probation.biz.mapper.EmpMetricValueMapper;
import com.epm.probation.biz.service.IEmpItemService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.ITemplateService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 汇算服务测试
 *
 * <p>关注落库三件事：得分位按版本行 id 覆盖、汇总按 data_id 覆盖、员工得分与出分时间同写。
 */
class AssessmentServiceImplTest {

    private static final String DATA_ID = "A001_E10086";

    private final IEmployeeService employeeService = mock(IEmployeeService.class);

    private final IEmpItemService empItemService = mock(IEmpItemService.class);

    private final ITemplateService templateService = mock(ITemplateService.class);

    private final EmpMetricValueMapper valueMapper = mock(EmpMetricValueMapper.class);

    private final EmpMetricResultMapper resultMapper = mock(EmpMetricResultMapper.class);

    private final EmpAssessmentMapper assessmentMapper = mock(EmpAssessmentMapper.class);

    private final AssessmentServiceImpl service = new AssessmentServiceImpl(employeeService,
            empItemService, templateService, valueMapper, resultMapper, assessmentMapper);

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                EmpMetricResult.class);
    }

    @BeforeEach
    void setUp() {
        Employee employee = new Employee();
        employee.setDataId(DATA_ID);
        when(employeeService.getOne(anyWrapper())).thenReturn(employee);

        EmpItem item = new EmpItem();
        item.setId(7001L);
        item.setDataId(DATA_ID);
        item.setItemType(ItemTypeEnum.ASSESSMENT.getCode());
        item.setTemplateId(11L);
        when(empItemService.getOne(anyWrapper())).thenReturn(item);

        TemplateMetricVO metric = new TemplateMetricVO();
        metric.setMetricId(101L);
        metric.setSortNo(1);
        metric.setMetricType(MetricTypeEnum.EVALUATION);
        metric.setWeight(new BigDecimal("100"));
        MetricRuleVO rule = new MetricRuleVO();
        rule.setRuleSeq(1);
        rule.setScore(85);
        rule.setSatisfyMode(SatisfyModeEnum.ALL);
        MetricCondVO cond = new MetricCondVO();
        cond.setMetricCode("A01");
        cond.setOperator(CompareOperatorEnum.GE);
        cond.setThresholdNum(new BigDecimal("80"));
        rule.setConds(List.of(cond));
        metric.setRules(List.of(rule));
        TemplateVO template = new TemplateVO();
        template.setMetrics(List.of(metric));
        when(templateService.detail(11L)).thenReturn(template);

        EmpMetricValue value = new EmpMetricValue();
        value.setMetricCode("A01");
        value.setNumValue(new BigDecimal("90"));
        value.setHasValue(1);
        when(valueMapper.selectList(anyWrapper())).thenReturn(List.of(value));
    }

    @Test
    @DisplayName("汇算得分位、汇总结果与员工得分一起落库")
    void calculate_hit_writesAllThreePlaces() {
        AssessmentCalculation result = service.calculate(DATA_ID, CalcSourceEnum.NODE_COMPLETE.getCode());

        assertEquals(new BigDecimal("85.00"), result.getFinalScore());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<EmpMetricResult>> hitsCaptor = ArgumentCaptor.forClass(List.class);
        verify(resultMapper).upsertBatch(hitsCaptor.capture());
        List<EmpMetricResult> savedHits = hitsCaptor.getValue();
        assertEquals(1, savedHits.size());
        assertEquals(101L, savedHits.get(0).getMetricId());
        assertEquals(new BigDecimal("85"), savedHits.get(0).getHitScore());
        assertEquals(1, savedHits.get(0).getHitRuleSeq());

        ArgumentCaptor<EmpAssessment> captor = ArgumentCaptor.forClass(EmpAssessment.class);
        verify(assessmentMapper).upsert(captor.capture());
        assertEquals(DATA_ID, captor.getValue().getDataId());
        assertEquals(new BigDecimal("85.00"), captor.getValue().getFinalScore());
        assertEquals(CalcSourceEnum.NODE_COMPLETE.getCode(), captor.getValue().getCalcSource());

        verify(employeeService).markScored(DATA_ID, new BigDecimal("85.00"));
    }

    @Test
    @DisplayName("未设评估事项时不汇算，也不产生任何落库")
    void calculate_noAssessmentItem_returnsNull() {
        when(empItemService.getOne(anyWrapper())).thenReturn(null);

        assertNull(service.calculate(DATA_ID, CalcSourceEnum.SCHEDULED.getCode()));
        verify(assessmentMapper, never()).upsert(any());
        verify(employeeService, never()).markScored(any(), any());
    }

    @Test
    @DisplayName("得分位已有行时由 upsert 覆盖，不再回查已有行")
    void calculate_existingHitRow_upsertInsteadOfUpdate() {
        service.calculate(DATA_ID, CalcSourceEnum.BEFORE_LAUNCH.getCode());

        // 唯一键 upsert 同时覆盖「新增」与「已有行」两种情况，逐行 update/insert 都不该再出现
        verify(resultMapper, never()).insert(any(EmpMetricResult.class));
        verify(resultMapper, never()).update(isNull(), any(Wrapper.class));
        verify(resultMapper, never()).selectList(anyWrapper());
        verify(assessmentMapper).upsert(any(EmpAssessment.class));
    }

    @Test
    @DisplayName("未命中规则时命中序号写空，不残留上一次的旧序号")
    void calculate_noHit_writesNullRuleSeq() {
        // 阈值抬到 95，90 分的考核值不再命中
        TemplateMetricVO metric = new TemplateMetricVO();
        metric.setMetricId(101L);
        metric.setSortNo(1);
        metric.setMetricType(MetricTypeEnum.EVALUATION);
        metric.setWeight(new BigDecimal("100"));
        MetricRuleVO rule = new MetricRuleVO();
        rule.setRuleSeq(3);
        rule.setScore(85);
        rule.setSatisfyMode(SatisfyModeEnum.ALL);
        MetricCondVO cond = new MetricCondVO();
        cond.setMetricCode("A01");
        cond.setOperator(CompareOperatorEnum.GE);
        cond.setThresholdNum(new BigDecimal("95"));
        rule.setConds(List.of(cond));
        metric.setRules(List.of(rule));
        TemplateVO template = new TemplateVO();
        template.setMetrics(List.of(metric));
        when(templateService.detail(11L)).thenReturn(template);

        service.calculate(DATA_ID, CalcSourceEnum.SCHEDULED.getCode());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<EmpMetricResult>> captor = ArgumentCaptor.forClass(List.class);
        verify(resultMapper).upsertBatch(captor.capture());
        EmpMetricResult saved = captor.getValue().get(0);
        assertNull(saved.getHitRuleSeq());
        assertEquals(0, saved.getHitScore().compareTo(BigDecimal.ZERO));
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
