package com.epm.probation.biz.domain;

import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 转正标准文案生成测试
 */
class StandardTextBuilderTest {

    @Test
    @DisplayName("单条件数值_符号两侧带空格")
    void 单条件数值_符号两侧带空格() {
        String text = StandardTextBuilder.build(1, SatisfyModeEnum.ALL, List.of(
                new StandardTextBuilder.Condition("试用期评估得分",
                        CompareOperatorEnum.GE, new BigDecimal("80"), null)));

        assertEquals("标准1：试用期评估得分 ≥ 80", text);
    }

    @Test
    @DisplayName("多条件且_用且连接")
    void 多条件且_用且连接() {
        String text = StandardTextBuilder.build(2, SatisfyModeEnum.ALL, List.of(
                new StandardTextBuilder.Condition("试用期评估得分",
                        CompareOperatorEnum.GE, new BigDecimal("80"), null),
                new StandardTextBuilder.Condition("违规次数",
                        CompareOperatorEnum.EQ, new BigDecimal("0"), null)));

        assertEquals("标准2：试用期评估得分 ≥ 80 且 违规次数 ＝ 0", text);
    }

    @Test
    @DisplayName("多条件或_用或连接")
    void 多条件或_用或连接() {
        String text = StandardTextBuilder.build(3, SatisfyModeEnum.ANY, List.of(
                new StandardTextBuilder.Condition("认证结果",
                        CompareOperatorEnum.TEXT_EQ, null, "通过"),
                new StandardTextBuilder.Condition("试用期评估得分",
                        CompareOperatorEnum.GE, new BigDecimal("90"), null)));

        assertEquals("标准3：认证结果 等于 通过 或 试用期评估得分 ≥ 90", text);
    }

    @Test
    @DisplayName("小数阈值_去掉尾随零")
    void 小数阈值_去掉尾随零() {
        String text = StandardTextBuilder.build(1, SatisfyModeEnum.ALL, List.of(
                new StandardTextBuilder.Condition("达成率",
                        CompareOperatorEnum.GE, new BigDecimal("85.50"), null)));

        assertEquals("标准1：达成率 ≥ 85.5", text);
    }
}
