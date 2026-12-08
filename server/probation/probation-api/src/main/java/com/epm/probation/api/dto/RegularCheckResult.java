package com.epm.probation.api.dto;

/**
 * 转正校验结果
 *
 * @param pass   是否放行
 * @param reason 阻断原因；放行时为空
 */
public record RegularCheckResult(boolean pass, String reason) {

    /**
     * 放行
     *
     * @return 校验结果
     */
    public static RegularCheckResult allowed() {
        return new RegularCheckResult(true, null);
    }

    /**
     * 阻断
     *
     * @param reason 原因
     * @return 校验结果
     */
    public static RegularCheckResult reject(String reason) {
        return new RegularCheckResult(false, reason);
    }
}
