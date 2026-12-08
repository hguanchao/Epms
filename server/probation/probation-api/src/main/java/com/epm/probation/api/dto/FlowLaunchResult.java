package com.epm.probation.api.dto;

/**
 * 基座流程发起结果
 *
 * @param success  是否发起成功
 * @param billId   基座单据ID，成功时有值
 * @param billCode 基座单据编码，成功时有值
 * @param message  失败原因，成功时为空
 */
public record FlowLaunchResult(boolean success, String billId, String billCode, String message) {

    /**
     * 发起成功
     *
     * @param billId   单据ID
     * @param billCode 单据编码
     * @return 发起结果
     */
    public static FlowLaunchResult ok(String billId, String billCode) {
        return new FlowLaunchResult(true, billId, billCode, null);
    }

    /**
     * 发起失败
     *
     * @param message 失败原因
     * @return 发起结果
     */
    public static FlowLaunchResult fail(String message) {
        return new FlowLaunchResult(false, null, null, message);
    }
}
