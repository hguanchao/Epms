package com.epm.probation.biz.adapter;

import com.epm.probation.api.dto.notify.NotifyMessage;
import lombok.AllArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 本地直发实现（默认）
 *
 * <p>{@code epm.notify.mq-enabled=false} 时生效：直接调邮件服务，成功即终态。
 * 没有 MQ 的环境（本地、单机）保持可用，不需要额外中间件。
 */
@Component
@AllArgsConstructor
@ConditionalOnProperty(prefix = "epm.notify", name = "mq-enabled",
        havingValue = "false", matchIfMissing = true)
public class LocalNotifyPublisher implements INotifyPublisher {

    private final IMailService mailService;

    @Override
    public NotifyResult publish(Long notifyId, NotifyMessage message) {
        IMailService.MailSendResult result = mailService.send(
                message.to(), message.subject(), message.html());
        return new NotifyResult(result.success(), channelName(), result.failReason());
    }

    @Override
    public boolean mqEnabled() {
        return false;
    }

    @Override
    public String channelName() {
        return "MAIL";
    }
}
