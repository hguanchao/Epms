package com.epm.probation.biz.adapter;

/**
 * 邮件通道
 *
 * <p>与 IMetricSourceAdapter 同样的边界思路：业务只依赖本接口，
 * SMTP 细节、开关与异常治理都收在实现里。
 */
public interface IMailService {

    /**
     * 发送 HTML 邮件
     *
     * @param to      收件人邮箱
     * @param subject 主题
     * @param html    正文
     * @return 发送结果
     */
    MailSendResult send(String to, String subject, String html);

    /**
     * 邮件发送结果
     *
     * @param success    是否成功
     * @param failReason 失败原因（成功为 null）
     */
    record MailSendResult(boolean success, String failReason) {

        public static MailSendResult ok() {
            return new MailSendResult(true, null);
        }

        public static MailSendResult fail(String reason) {
            return new MailSendResult(false, reason);
        }
    }
}
