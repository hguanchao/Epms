package com.epm.probation.biz.domain;

import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 评分标准文案生成
 *
 * <p>需求 4.1 规定文案格式 {@code 【10分】新员工成长路径 等于 按时完成 且 新员工带教鉴定 ≥80}。
 * 文案在服务端生成、随规则一起落库，前端只做展示：
 * 若两边各拼一次，格式一旦分叉，同一条规则会在不同页面显示成两个样子。
 *
 * <p>数值与文本的间距故意不一致（数值 {@code ≥80}、文本 {@code 等于 按时完成}），
 * 这是需求示例的写法，不要「顺手统一」。
 */
public final class ScoreStandardBuilder {

    private ScoreStandardBuilder() {
    }

    /**
     * 生成一条规则的评分标准文案
     *
     * @param score      规则得分
     * @param mode       条件满足方式，决定连接词「且」或「或」
     * @param conditions 条件列表，至少一条；为空时只返回分值前缀
     * @return 评分标准文案
     */
    public static String build(Integer score, SatisfyModeEnum mode, List<Condition> conditions) {
        String prefix = String.format("【%d分】", score == null ? 0 : score);
        if (conditions == null || conditions.isEmpty()) {
            return prefix;
        }
        SatisfyModeEnum satisfyMode = mode == null ? SatisfyModeEnum.ALL : mode;
        return prefix + conditions.stream()
                .map(ScoreStandardBuilder::renderCondition)
                .collect(Collectors.joining(" " + satisfyMode.getJoiner() + " "));
    }

    /**
     * 渲染单个条件
     *
     * @param condition 条件
     * @return 形如「新员工带教鉴定 ≥80」的片段
     */
    private static String renderCondition(Condition condition) {
        CompareOperatorEnum operator = condition.operator();
        String name = condition.metricName();
        if (operator == null) {
            return name;
        }
        if (operator.isNumeric()) {
            return name + " " + operator.getSymbol() + plain(condition.thresholdNum());
        }
        return name + " " + operator.getSymbol() + " " + condition.thresholdText();
    }

    /**
     * 阈值转纯文本：去掉科学计数法与无意义的尾随零
     *
     * @param value 阈值
     * @return 形如 80、80.5 的文本；空值返回空串
     */
    private static String plain(BigDecimal value) {
        if (value == null) {
            return "";
        }
        return value.stripTrailingZeros().toPlainString();
    }

    /**
     * 文案渲染所需的单个条件
     *
     * <p>刻意不直接接收实体：领域层不该为了拼一个字符串去依赖表结构，
     * 这样单元测试也不需要构造 {@code MetricScoreCond}。
     *
     * @param metricName    考核数据名称
     * @param operator      比较符
     * @param thresholdNum  数值阈值
     * @param thresholdText 文本阈值
     */
    public record Condition(String metricName, CompareOperatorEnum operator,
                            BigDecimal thresholdNum, String thresholdText) {
    }
}
