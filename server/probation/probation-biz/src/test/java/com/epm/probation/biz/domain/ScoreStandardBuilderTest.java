package com.epm.probation.biz.domain;

import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.List;

/**
 * 评分标准文案生成测试
 *
 * <p>文案随规则一起落库并被 AI Prompt 引用，格式错了不会报错，
 * 只会在页面和 Prompt 里显示成一句读不通的话。
 */
class ScoreStandardBuilderTest {

    @Test
    @DisplayName("数值与文本条件混合，按「且」连接，数值条件符号与数字之间不留空格")
    void build_numericAndTextConditions_joinsWithAnd() {
        List<ScoreStandardBuilder.Condition> conditions = List.of(
                new ScoreStandardBuilder.Condition("新员工成长路径", CompareOperatorEnum.TEXT_EQ,
                        null, "按时完成"),
                new ScoreStandardBuilder.Condition("新员工带教鉴定", CompareOperatorEnum.GE,
                        new BigDecimal("80"), null));

        String text = ScoreStandardBuilder.build(10, SatisfyModeEnum.ALL, conditions);

        assertEquals("【10分】新员工成长路径 等于 按时完成 且 新员工带教鉴定 ≥80", text);
    }

    @Test
    @DisplayName("满足方式为任一时用「或」连接")
    void build_anyMode_joinsWithOr() {
        List<ScoreStandardBuilder.Condition> conditions = List.of(
                new ScoreStandardBuilder.Condition("迟到次数", CompareOperatorEnum.EQ,
                        new BigDecimal("0"), null),
                new ScoreStandardBuilder.Condition("请假天数", CompareOperatorEnum.LE,
                        new BigDecimal("2"), null));

        String text = ScoreStandardBuilder.build(5, SatisfyModeEnum.ANY, conditions);

        assertEquals("【5分】迟到次数 ＝0 或 请假天数 ≤2", text);
    }

    @Test
    @DisplayName("阈值带尾随零时按纯文本输出，不出现科学计数法")
    void build_decimalThreshold_stripsTrailingZeros() {
        List<ScoreStandardBuilder.Condition> conditions = List.of(
                new ScoreStandardBuilder.Condition("业绩完成率", CompareOperatorEnum.GE,
                        new BigDecimal("80.5000"), null));

        String text = ScoreStandardBuilder.build(20, SatisfyModeEnum.ALL, conditions);

        assertEquals("【20分】业绩完成率 ≥80.5", text);
    }

    @Test
    @DisplayName("没有条件时只输出分值前缀，不抛异常")
    void build_emptyConditions_returnsPrefixOnly() {
        assertEquals("【0分】", ScoreStandardBuilder.build(0, SatisfyModeEnum.ALL, List.of()));
        assertEquals("【8分】", ScoreStandardBuilder.build(8, null, null));
    }
}
