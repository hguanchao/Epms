package com.epm.probation.biz.domain;

/**
 * 环节确认校验结果
 *
 * <p>三态而非布尔：{@code 幂等} 与 {@code 拒绝} 都不能确认失败——前者是重复点击，
 * 应返回成功且不写数据；后者是越权或状态不符，必须报错。混成一个布尔值就分不开了。
 *
 * @param idempotent 幂等命中（环节已完成），调用方直接返回成功，不再写任何数据
 * @param message    拒绝原因；为空表示允许确认
 */
public record NodeConfirmCheck(boolean idempotent, String message) {

    /**
     * 允许确认
     *
     * @return 校验结果
     */
    public static NodeConfirmCheck allow() {
        return new NodeConfirmCheck(false, null);
    }

    /**
     * 幂等命中：已确认过，按成功处理但不重复写
     *
     * @return 校验结果
     */
    public static NodeConfirmCheck alreadyConfirmed() {
        return new NodeConfirmCheck(true, null);
    }

    /**
     * 拒绝确认
     *
     * @param message 拒绝原因
     * @return 校验结果
     */
    public static NodeConfirmCheck reject(String message) {
        return new NodeConfirmCheck(false, message);
    }

    /**
     * 是否允许继续执行确认
     *
     * @return true 表示既非拒绝也非幂等，应写状态
     */
    public boolean allowed() {
        return message == null && !idempotent;
    }
}
