package com.epm.probation.biz.domain;

import com.epm.probation.api.dto.AssessmentCalculation;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.MetricTypeEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;
import com.epm.probation.api.vo.MetricCondVO;
import com.epm.probation.api.vo.MetricRuleVO;
import com.epm.probation.api.vo.TemplateMetricVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 指标汇算测试
 *
 * <p>钉住四个容易分叉的口径：规则优先级、未命中 0 分、ALL/ANY、权重与加减分。
 */
class ScoreCalculatorTest {

    @Test
    @DisplayName("多条规则同时满足时只取序号最小的一条")
    void calculate_multipleRulesHits_onlyFirstTaken() {
        TemplateMetricVO metric = metric(1L, MetricTypeEnum.EVALUATION, new BigDecimal("100"), 1,
                rule(2, 60, SatisfyModeEnum.ALL, cond("A01", CompareOperatorEnum.GE, "80")),
                rule(1, 100, SatisfyModeEnum.ALL, cond("A01", CompareOperatorEnum.GE, "80")));

        AssessmentCalculation result = ScoreCalculator.calculate(List.of(metric),
                Map.of("A01", value("80")));

        assertEquals(100, result.getHits().get(0).hitScore());
        assertEquals(1, result.getHits().get(0).hitRuleSeq());
        assertEquals(new BigDecimal("100.00"), result.getFinalScore());
    }

    @Test
    @DisplayName("未命中任何规则按 0 分，不命中规则序号为空")
    void calculate_noRuleHit_scoresZero() {
        TemplateMetricVO metric = metric(1L, MetricTypeEnum.EVALUATION, new BigDecimal("100"), 1,
                rule(1, 90, SatisfyModeEnum.ALL, cond("A01", CompareOperatorEnum.GE, "80")));

        AssessmentCalculation result = ScoreCalculator.calculate(List.of(metric),
                Map.of("A01", value("60")));

        assertEquals(0, result.getHits().get(0).hitScore());
        assertNull(result.getHits().get(0).hitRuleSeq());
        assertEquals(BigDecimal.ZERO.setScale(2), result.getFinalScore());
    }

    @Test
    @DisplayName("全部满足要求每个条件都成立")
    void calculate_allMode_oneConditionMiss_noHit() {
        TemplateMetricVO metric = metric(1L, MetricTypeEnum.EVALUATION, new BigDecimal("100"), 1,
                rule(1, 80, SatisfyModeEnum.ALL,
                        cond("A01", CompareOperatorEnum.GE, "80"),
                        cond("A02", CompareOperatorEnum.TEXT_EQ, "按时完成")));

        AssessmentCalculation result = ScoreCalculator.calculate(List.of(metric),
                Map.of("A01", value("90"), "A02", text("逾期")));

        assertEquals(0, result.getHits().get(0).hitScore());
    }

    @Test
    @DisplayName("任一满足命中一个条件即可")
    void calculate_anyMode_oneConditionHit_scores() {
        TemplateMetricVO metric = metric(1L, MetricTypeEnum.EVALUATION, new BigDecimal("100"), 1,
                rule(1, 70, SatisfyModeEnum.ANY,
                        cond("A01", CompareOperatorEnum.GE, "80"),
                        cond("A02", CompareOperatorEnum.TEXT_EQ, "按时完成")));

        AssessmentCalculation result = ScoreCalculator.calculate(List.of(metric),
                Map.of("A01", value("60"), "A02", text("按时完成")));

        assertEquals(70, result.getHits().get(0).hitScore());
    }

    @Test
    @DisplayName("考核数据显式空值不匹配规则，文本比较按文本内容")
    void calculate_emptyValue_noHit() {
        TemplateMetricVO metric = metric(1L, MetricTypeEnum.EVALUATION, new BigDecimal("100"), 1,
                rule(1, 80, SatisfyModeEnum.ALL, cond("A01", CompareOperatorEnum.GE, "80")));

        AssessmentCalculation empty = ScoreCalculator.calculate(List.of(metric),
                Map.of("A01", emptyValue()));
        assertEquals(0, empty.getHits().get(0).hitScore());

        TemplateMetricVO textMetric = metric(2L, MetricTypeEnum.EVALUATION, new BigDecimal("100"), 1,
                rule(1, 50, SatisfyModeEnum.ALL, cond("A02", CompareOperatorEnum.TEXT_NE, "不考核")));
        AssessmentCalculation textResult = ScoreCalculator.calculate(List.of(textMetric),
                Map.of("A02", text("优秀")));
        assertEquals(50, textResult.getHits().get(0).hitScore());
    }

    @Test
    @DisplayName("最终得分＝权重折算评估分＋加分－减分")
    void calculate_weightedBonusDeduct_finalScore() {
        List<TemplateMetricVO> metrics = List.of(
                metric(1L, MetricTypeEnum.EVALUATION, new BigDecimal("30"), 1,
                        rule(1, 80, SatisfyModeEnum.ALL, cond("A01", CompareOperatorEnum.GE, "80"))),
                metric(2L, MetricTypeEnum.BONUS, null, 2,
                        rule(1, 10, SatisfyModeEnum.ALL, cond("A02", CompareOperatorEnum.TEXT_EQ, "是"))),
                metric(3L, MetricTypeEnum.DEDUCTION, null, 3,
                        rule(1, 5, SatisfyModeEnum.ALL, cond("A03", CompareOperatorEnum.GE, "1"))));

        AssessmentCalculation result = ScoreCalculator.calculate(metrics, Map.of(
                "A01", value("85"), "A02", text("是"), "A03", value("2")));

        assertEquals(new BigDecimal("24.00"), result.getEvalScore());
        assertEquals(new BigDecimal("10.00"), result.getBonusScore());
        assertEquals(new BigDecimal("5.00"), result.getDeductScore());
        assertEquals(new BigDecimal("29.00"), result.getFinalScore());
    }

    @Test
    @DisplayName("权重 33.33% 三项相加按合计四舍五入，不逐项截断")
    void calculate_fractionalWeights_roundsTotalOnce() {
        List<TemplateMetricVO> metrics = java.util.stream.IntStream.range(0, 3)
                .mapToObj(index -> metric((long) index + 1, MetricTypeEnum.EVALUATION,
                        new BigDecimal("33.33"), index + 1,
                        rule(1, 1, SatisfyModeEnum.ALL, cond("A01", CompareOperatorEnum.GE, "0"))))
                .toList();

        AssessmentCalculation result = ScoreCalculator.calculate(metrics, Map.of("A01", value("1")));

        assertEquals(new BigDecimal("1.00"), result.getEvalScore());
    }

    @Test
    @DisplayName("没有指标时返回全零结果")
    void calculate_noMetrics_returnsZeros() {
        AssessmentCalculation result = ScoreCalculator.calculate(List.of(), Map.of());

        assertEquals(BigDecimal.ZERO.setScale(2), result.getFinalScore());
        assertEquals(0, result.getHits().size());
    }

    /**
     * 构造指标
     *
     * @param id     指标id
     * @param type   类型
     * @param weight 权重
     * @param sortNo 排序
     * @param rules  规则
     * @return 指标
     */
    private TemplateMetricVO metric(Long id, MetricTypeEnum type, BigDecimal weight, int sortNo,
                                    MetricRuleVO... rules) {
        TemplateMetricVO metric = new TemplateMetricVO();
        metric.setMetricId(id);
        metric.setMetricType(type);
        metric.setWeight(weight);
        metric.setSortNo(sortNo);
        metric.setRules(List.of(rules));
        return metric;
    }

    /**
     * 构造规则
     *
     * @param seq      序号
     * @param score    得分
     * @param mode     满足方式
     * @param conds    条件
     * @return 规则
     */
    private MetricRuleVO rule(int seq, int score, SatisfyModeEnum mode, MetricCondVO... conds) {
        MetricRuleVO rule = new MetricRuleVO();
        rule.setRuleSeq(seq);
        rule.setScore(score);
        rule.setSatisfyMode(mode);
        rule.setConds(List.of(conds));
        return rule;
    }

    /**
     * 构造数值条件
     *
     * @param code      数据编码
     * @param operator  比较符
     * @param threshold 阈值
     * @return 条件
     */
    private MetricCondVO cond(String code, CompareOperatorEnum operator, String threshold) {
        MetricCondVO cond = new MetricCondVO();
        cond.setMetricCode(code);
        cond.setOperator(operator);
        if (operator.isNumeric()) {
            cond.setThresholdNum(new BigDecimal(threshold));
        } else {
            cond.setThresholdText(threshold);
        }
        return cond;
    }

    /**
     * 构造数值值
     *
     * @param number 数值文本
     * @return 考核数据
     */
    private EmpMetricValue value(String number) {
        EmpMetricValue value = new EmpMetricValue();
        value.setNumValue(new BigDecimal(number));
        value.setHasValue(1);
        return value;
    }

    /**
     * 构造文本值
     *
     * @param text 文本
     * @return 考核数据
     */
    private EmpMetricValue text(String text) {
        EmpMetricValue value = new EmpMetricValue();
        value.setTextValue(text);
        value.setHasValue(1);
        return value;
    }

    /**
     * 构造显式空值
     *
     * @return 考核数据
     */
    private EmpMetricValue emptyValue() {
        EmpMetricValue value = new EmpMetricValue();
        value.setHasValue(0);
        return value;
    }
}
