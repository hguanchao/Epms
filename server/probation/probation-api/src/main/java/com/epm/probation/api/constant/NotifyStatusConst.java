package com.epm.probation.api.constant;

/**
 * 通知投递状态（ep_notify_log.status）
 *
 * <p>本地消息表语义：业务侧先落 {@link #PENDING}，投递成功后推进到
 * {@link #SUCCESS}（本地直发）或 {@link #DISPATCHED}（已入 MQ，等消费者回执）。
 * 失败按重试计数推进到 {@link #FAILED}，超过上限置 {@link #DEAD} 供人工重投。
 */
public final class NotifyStatusConst {

    /**
     * 待投递（业务已记账，尚未成功投出）
     */
    public static final int PENDING = 0;

    /**
     * 成功（邮件已受理或已入 MQ 并由消费者发送成功）
     */
    public static final int SUCCESS = 1;

    /**
     * 失败待重试
     */
    public static final int FAILED = 2;

    /**
     * 死信（重试超限，需人工介入）
     */
    public static final int DEAD = 3;

    /**
     * 已投递到 MQ，等待消费者回执
     */
    public static final int DISPATCHED = 4;

    private NotifyStatusConst() {
    }
}
