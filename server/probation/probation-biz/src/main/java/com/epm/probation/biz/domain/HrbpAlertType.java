package com.epm.probation.biz.domain;

/**
 * HRBP 告警类型
 *
 * <p>设计【4.5.2、8.1】：考核数据校验异常、自动发起失败、方案匹配异常
 * 需要主动通知员工 HRBP（P1 级，1 小时内介入）。通知走邮件，
 * 收件地址取 HRBP 在员工副本里的邮箱。
 */
public enum HrbpAlertType {

    /**
     * 考核数据校验异常（含关键数据缺失）
     */
    VERIFY_ABNORMAL("VERIFY", "考核数据校验异常"),

    /**
     * 转正自动发起失败（方案缺失、流程网关异常等）
     */
    LAUNCH_FAILED("LAUNCH", "转正自动发起失败"),

    /**
     * 方案匹配异常（岗位状态无法判定方案类型 / 无适用方案）
     */
    MATCH_ERROR("MATCH", "方案匹配异常");

    private final String code;

    private final String desc;

    HrbpAlertType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
