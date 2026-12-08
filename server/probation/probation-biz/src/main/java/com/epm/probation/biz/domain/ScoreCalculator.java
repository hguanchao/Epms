package com.epm.probation.biz.domain;

import com.epm.common.core.constant.IntConst;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.AssessmentCalculation;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.MetricTypeEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;
import com.epm.probation.api.vo.MetricCondVO;
import com.epm.probation.api.vo.MetricRuleVO;
import com.epm.probation.api.vo.TemplateMetricVO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 指标汇算（纯函数）
 *
 * <p>三条口径必须固定：
 * <ol>
 *   <li>同一指标命中多条规则时只取序号最小的一条，不叠加【需求 5.2】；</li>
 *   <li>未命中按 0 分，不能因为没配规则就给满分【QD-06】；</li>
 *   <li>加减分项直接取规则得分，不乘权重、不用计分上限【L-02、QD-07】。</li>
 * </ol>
 *
 * <p>分数按 {@code BigDecimal} 计算：单项折算保留 4 位中间精度、合计最后一次性
 * HALF_UP 到 2 位。逐项四舍五入再相加会在权重为 33.33% 这类配置下差 0.01 分。
 */
public final class ScoreCalculator {

    /**
     * 权重分母（百分数）
     */
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    /**
     * 单项折算的中间精度
     */
    private static final int SCALE_INNER = 4;

    /**
     * 对外分数精度
     */
    private static final int SCALE_SCORE = 2;

    private ScoreCalculator() {
    }

    /**
     * 汇算
     *
     * @param metrics 模板指标（权重、规则、条件已随模板版本固化）
     * @param values  员工考核数据，按编码索引
     * @return 汇算结果
     */
    public static AssessmentCalculation calculate(Collection<TemplateMetricVO> metrics,
                                                  Map<String, EmpMetricValue> values) {
        AssessmentCalculation result = new AssessmentCalculation();
        // 空模板也要返回 0.00 而不是 0：响应精度不能随有没有指标而变
        BigDecimal zero = BigDecimal.ZERO.setScale(SCALE_SCORE, RoundingMode.HALF_UP);
        result.setEvalScore(zero);
        result.setBonusScore(zero);
        result.setDeductScore(zero);
        result.setFinalScore(zero);
        result.setHits(new ArrayList<>());
        if (CollUtil.isEmpty(metrics)) {
            return result;
        }
        Map<String, EmpMetricValue> safeValues = values == null ? Map.of() : values;

        List<TemplateMetricVO> ordered = metrics.stream()
                .sorted(Comparator.comparing(TemplateMetricVO::getSortNo,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        BigDecimal eval = BigDecimal.ZERO;
        BigDecimal bonus = BigDecimal.ZERO;
        BigDecimal deduct = BigDecimal.ZERO;
        for (TemplateMetricVO metric : ordered) {
            MetricRuleVO hit = firstHit(metric, safeValues);
            int score = hit == null ? IntConst.ZERO : (hit.getScore() == null ? IntConst.ZERO : hit.getScore());
            Integer hitRuleSeq = hit == null ? null : hit.getRuleSeq();
            int sortNo = metric.getSortNo() == null ? IntConst.ZERO : metric.getSortNo();
            result.getHits().add(new AssessmentCalculation.MetricHit(
                    metric.getMetricId(), sortNo, score, hitRuleSeq));

            if (MetricTypeEnum.EVALUATION == metric.getMetricType()) {
                BigDecimal weight = metric.getWeight() == null ? BigDecimal.ZERO : metric.getWeight();
                eval = eval.add(BigDecimal.valueOf(score).multiply(weight)
                        .divide(HUNDRED, SCALE_INNER, RoundingMode.HALF_UP));
            } else if (MetricTypeEnum.BONUS == metric.getMetricType()) {
                bonus = bonus.add(BigDecimal.valueOf(score));
            } else if (MetricTypeEnum.DEDUCTION == metric.getMetricType()) {
                deduct = deduct.add(BigDecimal.valueOf(score));
            }
        }

        eval = eval.setScale(SCALE_SCORE, RoundingMode.HALF_UP);
        result.setEvalScore(eval);
        result.setBonusScore(bonus.setScale(SCALE_SCORE, RoundingMode.HALF_UP));
        result.setDeductScore(deduct.setScale(SCALE_SCORE, RoundingMode.HALF_UP));
        result.setFinalScore(eval.add(bonus).subtract(deduct).setScale(SCALE_SCORE, RoundingMode.HALF_UP));
        return result;
    }

    /**
     * 取第一个命中的规则
     *
     * @param metric 指标
     * @param values 考核数据
     * @return 命中的规则；未命中返回 null
     */
    private static MetricRuleVO firstHit(TemplateMetricVO metric, Map<String, EmpMetricValue> values) {
        if (CollUtil.isEmpty(metric.getRules())) {
            return null;
        }
        return metric.getRules().stream()
                .filter(rule -> rule != null)
                .sorted(Comparator.comparing(MetricRuleVO::getRuleSeq,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .filter(rule -> satisfy(rule, values))
                .findFirst()
                .orElse(null);
    }

    /**
     * 判定一条规则是否满足
     *
     * @param rule   规则
     * @param values 考核数据
     * @return 是否满足
     */
    private static boolean satisfy(MetricRuleVO rule, Map<String, EmpMetricValue> values) {
        if (CollUtil.isEmpty(rule.getConds())) {
            // 没有条件的规则恒真会让指标白拿分，配置期已被 TemplateRuleChecker 拦住，这里再兜一层
            return false;
        }
        boolean requireAll = SatisfyModeEnum.ANY != rule.getSatisfyMode();
        for (MetricCondVO cond : rule.getConds()) {
            if (cond == null) {
                if (requireAll) {
                    return false;
                }
                continue;
            }
            boolean hit = match(cond, values.get(cond.getMetricCode()));
            if (requireAll && !hit) {
                return false;
            }
            if (!requireAll && hit) {
                return true;
            }
        }
        return requireAll;
    }

    /**
     * 判定单个条件
     *
     * @param cond  条件
     * @param value 考核数据值
     * @return 是否命中
     */
    private static boolean match(MetricCondVO cond, EmpMetricValue value) {
        if (value == null || !IntConst.ONE.equals(value.getHasValue())) {
            // 区分「没有值」与「取到空值」：两者都不满足规则，不能按 0 或空字符串参与比较
            return false;
        }
        CompareOperatorEnum operator = cond.getOperator();
        if (operator == null) {
            return false;
        }
        if (operator.isNumeric()) {
            BigDecimal actual = value.getNumValue();
            BigDecimal threshold = cond.getThresholdNum();
            if (actual == null || threshold == null) {
                return false;
            }
            int cmp = actual.compareTo(threshold);
            return switch (operator) {
                case GT -> cmp > 0;
                case GE -> cmp >= 0;
                case LT -> cmp < 0;
                case LE -> cmp <= 0;
                case EQ -> cmp == 0;
                case NE -> cmp != 0;
                default -> false;
            };
        }
        String actual = value.getTextValue();
        String threshold = cond.getThresholdText();
        if (StrUtil.isBlank(actual) || threshold == null) {
            return false;
        }
        boolean equal = actual.trim().equals(threshold.trim());
        return operator == CompareOperatorEnum.TEXT_EQ ? equal : !equal;
    }
}
