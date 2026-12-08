package com.epm.probation.api.dto.notify;

/**
 * 通知投递消息
 *
 * <p>业务侧完成「收件人解析 + 内容渲染」后投递本消息；本地模式直接发信，
 * MQ 模式交给消费者发送，失败由 MQ 重试、超限进死信。
 *
 * @param channel      渠道：MAIL
 * @param receiverId   接收人ID（幂等与日志排查用）
 * @param receiverName 接收人姓名
 * @param to           收件地址（邮箱）
 * @param subject      主题
 * @param html         正文
 */
public record NotifyMessage(String channel, String receiverId, String receiverName,
                            String to, String subject, String html) {

    /**
     * 邮件消息
     */
    public static NotifyMessage mail(String receiverId, String receiverName,
                                     String to, String subject, String html) {
        return new NotifyMessage("MAIL", receiverId, receiverName, to, subject, html);
    }
}
