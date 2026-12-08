package com.epm.probation.api.dto;

/**
 * 转正发起前置校验结果
 *
 * <p>三态：{@code 允许}、{@code 跳过}（定时任务的正常情况，不算失败）、{@code 阻断}。
 * 跳过与阻断必须分开：前者不写日志告警，后者要置「发起失败」并提示重试。
 *
 * @param skip    是否跳过（时间未到、当日已发起过）
 * @param message 阻断原因；为空表示允许发起
 */
public record LaunchCheck(boolean skip, String message) {

    /**
     * 允许发起
     *
     * @return 校验结果
     */
    public static LaunchCheck allow() {
        return new LaunchCheck(false, null);
    }

    /**
     * 跳过（非错误）
     *
     * @return 校验结果
     */
    public static LaunchCheck skipping() {
        return new LaunchCheck(true, null);
    }

    /**
     * 阻断发起
     *
     * @param message 原因
     * @return 校验结果
     */
    public static LaunchCheck reject(String message) {
        return new LaunchCheck(false, message);
    }

    /**
     * 是否允许发起
     *
     * @return true 表示既不跳过也不阻断
     */
    public boolean allowed() {
        return !skip && message == null;
    }
}
