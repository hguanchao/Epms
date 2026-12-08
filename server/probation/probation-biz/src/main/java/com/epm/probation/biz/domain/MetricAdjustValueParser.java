package com.epm.probation.biz.domain;

import com.epm.common.core.utils.StrUtil;

import java.math.BigDecimal;

/**
 * 调整取值解析（纯函数）
 *
 * <p>数值与文本分开落列：数值类只写 {@code num_value}，文本类只写 {@code text_value}。
 * 空串按置空处理（{@code has_value=0}），不做「空串也是文本值」的猜测。
 */
public final class MetricAdjustValueParser {

    /**
     * 文本列长度，与 ep_emp_metric_value.text_value 一致
     */
    private static final int TEXT_MAX_LENGTH = 128;

    /**
     * 数值列小数位，与 ep_emp_metric_value.num_value 一致
     */
    private static final int NUM_SCALE = 4;

    private MetricAdjustValueParser() {
    }

    /**
     * 解析前端传入的调整值
     *
     * @param dataType 数据类型 1数值 2文本
     * @param value    原始值，null 或空串表示置空
     * @return 解析结果；error 非空表示整单应拒绝
     */
    public static MetricAdjustParsed parse(Integer dataType, String value) {
        if (StrUtil.isBlank(value)) {
            return MetricAdjustParsed.empty();
        }
        if (Integer.valueOf(1).equals(dataType)) {
            try {
                BigDecimal number = new BigDecimal(value.trim());
                if (number.scale() > NUM_SCALE) {
                    return MetricAdjustParsed.error("数值最多保留 4 位小数");
                }
                return MetricAdjustParsed.number(number);
            } catch (NumberFormatException ex) {
                return MetricAdjustParsed.error("数值格式不正确");
            }
        }
        if (Integer.valueOf(2).equals(dataType)) {
            if (value.length() > TEXT_MAX_LENGTH) {
                return MetricAdjustParsed.error("文本长度不能超过 128 个字符");
            }
            return MetricAdjustParsed.text(value);
        }
        return MetricAdjustParsed.error("不支持的数据类型");
    }

    /**
     * 解析结果
     *
     * @param numValue  数值列
     * @param textValue 文本列
     * @param hasValue  是否有值 1有 0无
     * @param error     解析失败原因，成功时为 null
     */
    public record MetricAdjustParsed(BigDecimal numValue, String textValue, Integer hasValue, String error) {

        private static final MetricAdjustParsed EMPTY = new MetricAdjustParsed(null, null, 0, null);

        /**
         * 置空
         */
        public static MetricAdjustParsed empty() {
            return EMPTY;
        }

        /**
         * 数值
         */
        public static MetricAdjustParsed number(BigDecimal value) {
            return new MetricAdjustParsed(value, null, 1, null);
        }

        /**
         * 文本
         */
        public static MetricAdjustParsed text(String value) {
            return new MetricAdjustParsed(null, value, 1, null);
        }

        /**
         * 失败
         */
        public static MetricAdjustParsed error(String reason) {
            return new MetricAdjustParsed(null, null, null, reason);
        }
    }
}
