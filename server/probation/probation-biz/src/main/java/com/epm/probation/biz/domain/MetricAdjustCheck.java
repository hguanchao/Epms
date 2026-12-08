package com.epm.probation.biz.domain;

/**
 * 数据调整可编辑性判定结果
 *
 * @param allowed 是否允许调整指标计算类数据
 * @param reason  不允许时的原因，允许时为 null
 */
public record MetricAdjustCheck(boolean allowed, String reason) {

    /**
     * 允许
     */
    public static MetricAdjustCheck allow() {
        return new MetricAdjustCheck(true, null);
    }

    /**
     * 拒绝
     */
    public static MetricAdjustCheck reject(String reason) {
        return new MetricAdjustCheck(false, reason);
    }
}
