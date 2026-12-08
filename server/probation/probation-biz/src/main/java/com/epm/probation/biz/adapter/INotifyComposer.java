package com.epm.probation.biz.adapter;

import com.epm.probation.api.dto.notify.NotifyMessage;

/**
 * 通知消息组装器
 *
 * <p>负责「解析收件地址 + 渲染内容」，不负责发送：发送统一由
 * {@link INotifyPublisher} 与通知投递编排处理，便于本地直发/MQ 切换。
 */
public interface INotifyComposer {

    /**
     * 组装催办消息
     *
     * @param receiverId   接收人ID
     * @param receiverName 接收人名称
     * @param content      催办纯文本
     * @return 组装结果；缺邮箱时 message 为 null 并带原因
     */
    ComposeResult compose(String receiverId, String receiverName, String content);

    /**
     * 组装结果
     *
     * @param message    消息内容，失败为 null
     * @param failReason 失败原因，成功为 null
     */
    record ComposeResult(NotifyMessage message, String failReason) {

        public boolean ok() {
            return message != null;
        }

        public static ComposeResult fail(String reason) {
            return new ComposeResult(null, reason);
        }
    }
}
