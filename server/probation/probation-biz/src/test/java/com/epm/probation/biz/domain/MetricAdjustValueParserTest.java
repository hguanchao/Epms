package com.epm.probation.biz.domain;

import com.epm.probation.biz.domain.MetricAdjustValueParser.MetricAdjustParsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * 调整取值解析测试
 */
class MetricAdjustValueParserTest {

    @Test
    @DisplayName("数值类接受负数与小数")
    void parse_numeric_negativeDecimal() {
        MetricAdjustParsed result = MetricAdjustValueParser.parse(1, "-92.35");

        assertNull(result.error());
        assertEquals(new BigDecimal("-92.35"), result.numValue());
        assertNull(result.textValue());
        assertEquals(1, result.hasValue());
    }

    @Test
    @DisplayName("空串与null都按置空处理")
    void parse_blank_emptied() {
        assertSame(MetricAdjustParsed.empty(), MetricAdjustValueParser.parse(1, null));
        assertSame(MetricAdjustParsed.empty(), MetricAdjustValueParser.parse(2, "  "));
        MetricAdjustParsed result = MetricAdjustValueParser.parse(2, "");
        assertNull(result.numValue());
        assertNull(result.textValue());
        assertEquals(0, result.hasValue());
    }

    @Test
    @DisplayName("数值格式错误时整单拒绝")
    void parse_numericInvalid_error() {
        assertEquals("数值格式不正确", MetricAdjustValueParser.parse(1, "优秀").error());
    }

    @Test
    @DisplayName("超过数据库小数位时拒绝")
    void parse_numericScaleTooLarge_error() {
        assertEquals("数值最多保留 4 位小数", MetricAdjustValueParser.parse(1, "1.23456").error());
    }

    @Test
    @DisplayName("文本类保留候选值")
    void parse_text_keepsValue() {
        MetricAdjustParsed result = MetricAdjustValueParser.parse(2, "不考核");

        assertEquals("不考核", result.textValue());
        assertNull(result.numValue());
        assertEquals(1, result.hasValue());
    }

    @Test
    @DisplayName("超长文本被拒绝")
    void parse_textTooLong_error() {
        assertEquals("文本长度不能超过 128 个字符",
                MetricAdjustValueParser.parse(2, "x".repeat(129)).error());
    }

    @Test
    @DisplayName("未知数据类型被拒绝")
    void parse_unknownType_error() {
        assertEquals("不支持的数据类型", MetricAdjustValueParser.parse(9, "1").error());
    }
}
