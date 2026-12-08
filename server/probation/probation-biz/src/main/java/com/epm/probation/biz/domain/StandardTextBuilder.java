package com.epm.probation.biz.domain;

import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 转正标准文案生成
 *
 * <p>需求 4.3.5 要求文案形如「标准1：试用期评估得分 ≥ 80」。与指标评分标准的区别是：
 * <ul>
 *   <li>带「标准N：」前缀，员工端与 AI Prompt 直接引用；</li>
 *   <li>数值条件符号两侧都有空格（{@code ≥ 80}），与指标文案的 {@code ≥80} 不同。</li>
 * </ul>
 * 两处格式不同是需求原文的写法差异，不要「顺手统一」——AI Prompt 与页面展示都按原文对齐。
 */
public final class StandardTextBuilder {

    /**
     * 文案前缀
     */
    private static final String PREFIX = "标准";

    private StandardTextBuilder() {
    }

    /**
     * 生成一条标准的文案
     *
     * @param seqNo      标准序号，从 1 开始
     * @param mode       条件连接方式
     * @param conditions 条件列表
     * @return 形如「标准1：试用期评估得分 ≥ 80」的文案
     */
    public static String build(int seqNo, SatisfyModeEnum mode, List<Condition> conditions) {
        SatisfyModeEnum satisfyMode = mode == null ? SatisfyModeEnum.ALL : mode;
        String body = conditions == null ? "" : conditions.stream()
                .map(StandardTextBuilder::renderCondition)
                .collect(Collectors.joining(" " + satisfyMode.getJoiner() + " "));
        return PREFIX + seqNo + "：" + body;
    }

    /**
     * 渲染单个条件
     *
     * @param condition 条件
     * @return 形如「试用期评估得分 ≥ 80」
     */
    private static String renderCondition(Condition condition) {
        CompareOperatorEnum operator = condition.operator();
        String name = condition.metricName();
        if (operator == null) {
            return name;
        }
        if (operator.isNumeric()) {
            return name + " " + operator.getSymbol() + " " + plain(condition.thresholdNum());
        }
        return name + " " + operator.getSymbol() + " " + condition.thresholdText();
    }

    /**
     * 阈值转纯文本，去掉科学计数法与无意义尾随零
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
     * <p>不直接接收实体：领域层拼字符串不该依赖表结构，单元测试也不必构造
     * {@code SchemeStandardCond}。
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
