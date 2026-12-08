package com.epm.probation.biz.domain;

import java.util.Date;

/**
 * 通知重试策略
 *
 * <p>指数退避：1、2、4 分钟。与 MQ 自带重试互补——MQ 重试兜「消费进程崩了」，
 * 本策略驱动本地消息表补偿重投，节奏与次数可观测、可人工干预。
 */
public final class NotifyRetryPolicy {

    private static final long BASE_MINUTES = 1L;

    private static final long MILLIS_PER_MINUTE = 60_000L;

    private NotifyRetryPolicy() {
    }

    /**
     * 计算下次重试时间
     *
     * @param retryCount 已重试次数（本次失败后的累计值，从 1 开始）
     * @param now        当前时间
     * @return 下次重试时间
     */
    public static Date nextRetryTime(int retryCount, Date now) {
        long minutes = BASE_MINUTES * (1L << Math.max(retryCount - 1, 0));
        return new Date(now.getTime() + minutes * MILLIS_PER_MINUTE);
    }

    /**
     * 是否应置死信
     *
     * @param retryCount 本次失败后的累计重试次数
     * @param maxRetry   最大重试次数
     * @return true 表示不再重试
     */
    public static boolean shouldDead(int retryCount, int maxRetry) {
        return retryCount >= maxRetry;
    }
}
