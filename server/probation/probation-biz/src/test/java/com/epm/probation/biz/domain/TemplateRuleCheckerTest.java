package com.epm.probation.biz.domain;

import com.epm.probation.api.dto.TemplateMetricDTO;
import com.epm.probation.api.dto.TemplateNodeDTO;
import com.epm.probation.api.entity.Metric;
import com.epm.probation.api.enums.ExecutorTypeEnum;
import com.epm.probation.api.enums.MetricTypeEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 模板保存期校验的单元测试
 *
 * <p>重点覆盖权重规则：这是模板保存唯一的强校验，且漏掉时的表现是
 * 「保存成功、汇算得分异常」，线上极难定位。
 */
class TemplateRuleCheckerTest {

    @Test
    @DisplayName("常规区权重合计等于100_校验通过")
    void 权重合计等于100_校验通过() {
        Map<Long, Metric> metrics = Map.of(
                1L, evaluation(1L, "指标A"),
                2L, evaluation(2L, "指标B"));

        List<String> errors = TemplateRuleChecker.checkMetrics(
                List.of(item(1L, "60"), item(2L, "40")), metrics, Collections.emptySet());

        assertTrue(errors.isEmpty(), "预期无错误，实际：" + errors);
    }

    @Test
    @DisplayName("常规区权重合计不等于100_提示当前合计")
    void 权重合计不等于100_提示当前合计() {
        Map<Long, Metric> metrics = Map.of(
                1L, evaluation(1L, "指标A"),
                2L, evaluation(2L, "指标B"));

        List<String> errors = TemplateRuleChecker.checkMetrics(
                List.of(item(1L, "60"), item(2L, "30")), metrics, Collections.emptySet());

        assertEquals(1, errors.size());
        assertTrue(errors.get(0).contains("90"), "错误信息要带上实际合计，便于 HR 定位：" + errors.get(0));
    }

    @Test
    @DisplayName("评估项缺权重_拒绝")
    void 评估项缺权重_拒绝() {
        Map<Long, Metric> metrics = Map.of(1L, evaluation(1L, "指标A"));

        List<String> errors = TemplateRuleChecker.checkMetrics(
                List.of(item(1L, null)), metrics, Collections.emptySet());

        assertTrue(errors.get(0).contains("缺少权重"), errors.toString());
    }

    @Test
    @DisplayName("评估项权重非整数_拒绝")
    void 评估项权重非整数_拒绝() {
        Map<Long, Metric> metrics = Map.of(1L, evaluation(1L, "指标A"));

        List<String> errors = TemplateRuleChecker.checkMetrics(
                List.of(item(1L, "33.5")), metrics, Collections.emptySet());

        assertTrue(errors.stream().anyMatch(msg -> msg.contains("正整数")), errors.toString());
    }

    @Test
    @DisplayName("加减分项带非零权重_拒绝")
    void 加减分项带非零权重_拒绝() {
        Metric bonus = new Metric();
        bonus.setId(1L);
        bonus.setMetricName("加分项A");
        bonus.setMetricType(MetricTypeEnum.BONUS.getCode());
        bonus.setStatus(1);
        bonus.setIsCurrent(1);

        List<String> errors = TemplateRuleChecker.checkMetrics(
                List.of(item(1L, "10")), Map.of(1L, bonus), Collections.emptySet());

        assertTrue(errors.get(0).contains("不能设置权重"), errors.toString());
    }

    @Test
    @DisplayName("加减分项传零权重_视为未填并通过")
    void 加减分项传零权重_视为未填并通过() {
        Metric deduction = new Metric();
        deduction.setId(1L);
        deduction.setMetricName("减分项A");
        deduction.setMetricType(MetricTypeEnum.DEDUCTION.getCode());
        deduction.setStatus(1);
        deduction.setIsCurrent(1);

        // 加减分项之外仍需一条满权重的评估项，否则权重和不可能等于 100
        List<String> errors = TemplateRuleChecker.checkMetrics(
                List.of(item(1L, "0"), item(2L, "100")),
                Map.of(1L, deduction, 2L, evaluation(2L, "指标B")), Collections.emptySet());

        assertTrue(errors.isEmpty(), errors.toString());
    }

    @Test
    @DisplayName("同一指标重复添加_拒绝")
    void 同一指标重复添加_拒绝() {
        Map<Long, Metric> metrics = Map.of(1L, evaluation(1L, "指标A"));

        List<String> errors = TemplateRuleChecker.checkMetrics(
                List.of(item(1L, "50"), item(1L, "50")), metrics, Collections.emptySet());

        assertTrue(errors.stream().anyMatch(msg -> msg.contains("重复添加")), errors.toString());
    }

    @Test
    @DisplayName("新增引用已停用指标_拒绝")
    void 新增引用已停用指标_拒绝() {
        Metric disabled = evaluation(1L, "指标A");
        disabled.setStatus(0);

        List<String> errors = TemplateRuleChecker.checkMetrics(
                List.of(item(1L, "100")), Map.of(1L, disabled), Collections.emptySet());

        assertTrue(errors.get(0).contains("已停用"), errors.toString());
    }

    @Test
    @DisplayName("已引用指标后来停用_允许保留")
    void 已引用指标后来停用_允许保留() {
        Metric disabled = evaluation(1L, "指标A");
        disabled.setStatus(0);

        List<String> errors = TemplateRuleChecker.checkMetrics(
                List.of(item(1L, "100")), Map.of(1L, disabled), Set.of(1L));

        assertTrue(errors.isEmpty(), "已引用不受影响，实际：" + errors);
    }

    @Test
    @DisplayName("环节重复出现_拒绝")
    void 环节重复出现_拒绝() {
        TemplateNodeDTO node = new TemplateNodeDTO();
        node.setNodeType(NodeTypeEnum.TARGET_CONFIRM);
        node.setExecutorType(ExecutorTypeEnum.DIRECT_LEADER);

        List<String> errors = TemplateRuleChecker.checkNodes(List.of(node, node));

        assertTrue(errors.get(0).contains("只能添加一次"), errors.toString());
    }

    @Test
    @DisplayName("指定人员未指定具体人_拒绝")
    void 指定人员未指定具体人_拒绝() {
        TemplateNodeDTO node = new TemplateNodeDTO();
        node.setNodeType(NodeTypeEnum.RESULT_CONFIRM);
        node.setExecutorType(ExecutorTypeEnum.SPECIFIED);

        List<String> errors = TemplateRuleChecker.checkNodes(List.of(node));

        assertTrue(errors.get(0).contains("必须指定具体人员"), errors.toString());
    }

    /**
     * 构造评估项
     *
     * @param id   指标id
     * @param name 指标名称
     * @return 指标实体
     */
    private Metric evaluation(Long id, String name) {
        Metric metric = new Metric();
        metric.setId(id);
        metric.setMetricName(name);
        metric.setMetricType(MetricTypeEnum.EVALUATION.getCode());
        metric.setStatus(1);
        metric.setIsCurrent(1);
        return metric;
    }

    /**
     * 构造指标项入参
     *
     * @param metricId 指标id
     * @param weight   权重，null 表示不传
     * @return 指标项入参
     */
    private TemplateMetricDTO item(Long metricId, String weight) {
        TemplateMetricDTO dto = new TemplateMetricDTO();
        dto.setMetricId(metricId);
        dto.setWeight(weight == null ? null : new BigDecimal(weight));
        return dto;
    }
}
