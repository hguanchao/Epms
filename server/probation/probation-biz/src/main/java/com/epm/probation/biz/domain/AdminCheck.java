package com.epm.probation.biz.domain;

/**
 * 管理端写操作的通用判定结果
 *
 * @param allowed 是否允许操作
 * @param reason  不允许时的原因，允许时为 null
 */
public record AdminCheck(boolean allowed, String reason) {

    /**
     * 允许
     */
    public static AdminCheck allow() {
        return new AdminCheck(true, null);
    }

    /**
     * 拒绝
     */
    public static AdminCheck reject(String reason) {
        return new AdminCheck(false, reason);
    }
}
