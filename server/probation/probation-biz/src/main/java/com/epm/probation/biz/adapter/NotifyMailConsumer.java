package com.epm.probation.biz.adapter;

import com.epm.common.core.utils.JsonUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.constant.NotifyStatusConst;
import com.epm.probation.api.dto.notify.NotifyMessage;
import com.epm.probation.api.entity.NotifyLog;
import com.epm.probation.biz.config.NotifyProperties;
import com.epm.probation.biz.domain.NotifyRetryPolicy;
import com.epm.probation.biz.service.INotifyLogService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.common.message.MessageExt;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 通知邮件消费者
 *
 * <p>ACK 语义：处理完（无论成功还是已记录失败）才返回 CONSUME_SUCCESS；
 * 数据库/反序列化异常返回 RECONSUME_LATER 交给 MQ 重试兜底。
 *
 * <p>失败不在 MQ 里反复重试，而是写回本地消息表（status=2 + 退避时间），
 * 由 notifyRetry 任务统一重投——重试节奏可观测、可人工干预，死信也在业务表里。
 */
@Slf4j
@Component
@AllArgsConstructor
@ConditionalOnProperty(prefix = "epm.notify", name = "mq-enabled", havingValue = "true")
public class NotifyMailConsumer implements MessageListenerConcurrently {

    private final IMailService mailService;

    private final INotifyLogService notifyLogService;

    private final NotifyProperties properties;

    @Override
    public ConsumeConcurrentlyStatus consumeMessage(List<MessageExt> messages,
                                                    ConsumeConcurrentlyContext context) {
        for (MessageExt message : messages) {
            if (!consumeOne(message)) {
                return ConsumeConcurrentlyStatus.RECONSUME_LATER;
            }
        }
        return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
    }

    /**
     * @return false 表示需要 MQ 重投（基础设施异常）
     */
    private boolean consumeOne(MessageExt message) {
        Long notifyId = parseNotifyId(message);
        if (notifyId == null) {
            log.warn("通知消息缺少合法 key，丢弃 msgId={}", message.getMsgId());
            return true;
        }
        NotifyLog logEntry;
        try {
            logEntry = notifyLogService.getById(notifyId);
        } catch (Exception e) {
            log.error("查询通知日志失败，交给 MQ 重试 notifyId={}", notifyId, e);
            return false;
        }
        if (logEntry == null) {
            log.warn("通知日志不存在，丢弃消息 notifyId={}", notifyId);
            return true;
        }
        if (Objects.equals(logEntry.getStatus(), NotifyStatusConst.SUCCESS)) {
            // 幂等：重复投递/重复消费不重复发信
            return true;
        }
        NotifyMessage content;
        try {
            content = JsonUtil.toBean(new String(message.getBody(), StandardCharsets.UTF_8),
                    NotifyMessage.class);
        } catch (Exception e) {
            markDead(notifyId, logEntry, "消息体解析失败");
            return true;
        }
        if (content == null || StrUtil.isBlank(content.to())) {
            markDead(notifyId, logEntry, "消息缺少收件地址");
            return true;
        }

        IMailService.MailSendResult result;
        try {
            result = mailService.send(content.to(), content.subject(), content.html());
        } catch (Exception e) {
            String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            result = IMailService.MailSendResult.fail(reason);
        }

        int retryCount = logEntry.getRetryCount() == null ? 0 : logEntry.getRetryCount();
        if (result.success()) {
            safeUpdate(notifyId, NotifyStatusConst.SUCCESS, null, retryCount, null);
            return true;
        }
        int nextRetry = retryCount + 1;
        if (NotifyRetryPolicy.shouldDead(nextRetry, properties.getMaxRetry())) {
            safeUpdate(notifyId, NotifyStatusConst.DEAD, result.failReason(), nextRetry, null);
            log.error("通知进入死信 notifyId={}, reason={}", notifyId, result.failReason());
        } else {
            safeUpdate(notifyId, NotifyStatusConst.FAILED, result.failReason(), nextRetry,
                    NotifyRetryPolicy.nextRetryTime(nextRetry, new Date()));
        }
        return true;
    }

    private void safeUpdate(Long notifyId, int status, String reason, int retryCount, Date nextRetry) {
        try {
            notifyLogService.updateDelivery(notifyId, status, reason, retryCount, nextRetry);
        } catch (Exception e) {
            // 状态更新失败：消息已 ACK，补偿任务会因状态未推进再次扫到并重投
            log.error("通知状态更新失败 notifyId={}, status={}", notifyId, status, e);
        }
    }

    private Long parseNotifyId(MessageExt message) {
        String keys = message.getKeys();
        if (StrUtil.isBlank(keys)) {
            return null;
        }
        try {
            return Long.valueOf(keys.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void markDead(Long notifyId, NotifyLog logEntry, String reason) {
        int retryCount = logEntry.getRetryCount() == null ? 0 : logEntry.getRetryCount();
        safeUpdate(notifyId, NotifyStatusConst.DEAD, reason, retryCount, null);
        log.error("通知进入死信 notifyId={}, reason={}", notifyId, reason);
    }
}
