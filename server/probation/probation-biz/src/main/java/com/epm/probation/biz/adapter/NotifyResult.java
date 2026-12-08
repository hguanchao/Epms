package com.epm.probation.biz.adapter;

/**
 * 通知发送结果
 *
 * @param success   是否发送成功
 * @param channel   实际渠道，未接入时填 NOOP
 * @param failReason 失败原因，成功时为 null
 */
public record NotifyResult(boolean success, String channel, String failReason) {

    /**
     * 模拟发送成功（未接真实通道时留痕用）
     */
    public static NotifyResult noop() {
        return new NotifyResult(true, "NOOP", null);
    }
}
