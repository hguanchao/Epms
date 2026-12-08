package com.epm.probation.api.dto;

import java.math.BigDecimal;

/**
 * 上游取数结果
 *
 * <p>{@code present} 区分两件不能混的事：
 * <ul>
 *   <li>{@code false}：上游当日没有返回这一项——不动数据库原值；</li>
 *   <li>{@code true} 但 num/text 都空：上游明确返回空——写 {@code has_value=0}。</li>
 * </ul>
 * 混成一件事会把「没推送」误判成「数据缺失」，造成大面积校验异常。
 *
 * @param present    上游是否返回了结果
 * @param numValue   数值类取值
 * @param textValue  文本类取值
 * @param dataPeriod 数据期间 yyyy-MM / yyyy-MM-dd
 */
public record MetricFetchValue(boolean present, BigDecimal numValue, String textValue, String dataPeriod) {

    /**
     * 上游未返回
     *
     * @return 取数结果
     */
    public static MetricFetchValue absent() {
        return new MetricFetchValue(false, null, null, null);
    }

    /**
     * 上游返回数值
     *
     * @param value  数值
     * @param period 数据期间
     * @return 取数结果
     */
    public static MetricFetchValue num(BigDecimal value, String period) {
        return new MetricFetchValue(true, value, null, period);
    }

    /**
     * 上游返回文本
     *
     * @param value  文本
     * @param period 数据期间
     * @return 取数结果
     */
    public static MetricFetchValue text(String value, String period) {
        return new MetricFetchValue(true, null, value, period);
    }

    /**
     * 上游返回空值
     *
     * @param period 数据期间
     * @return 取数结果
     */
    public static MetricFetchValue empty(String period) {
        return new MetricFetchValue(true, null, null, period);
    }
}
