package com.epm.probation.biz.adapter;

import com.epm.probation.api.dto.notify.NotifyMessage;

/**
 * 通知投递器
 *
 * <p>两种实现：本地直发（默认，直接调邮件服务）与 MQ 投递（同步发送等
 * {@code SEND_OK} 才算投递成功）。业务侧不关心实现，只依据返回结果推进
 * 本地消息表状态。
 */
public interface INotifyPublisher {

    /**
     * 投递一条通知
     *
     * @param notifyId 通知日志主键，作为 MQ 消息 key 与消费幂等依据
     * @param message  消息内容
     * @return 投递结果；MQ 模式下 success 表示已入队，不代表已发送
     */
    NotifyResult publish(Long notifyId, NotifyMessage message);

    /**
     * 是否 MQ 投递（决定投递成功后的日志状态：已投递待消费 vs 已成功）
     */
    boolean mqEnabled();

    /**
     * 渠道标识，写入通知日志
     */
    String channelName();
}
