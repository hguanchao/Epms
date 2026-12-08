package com.epm.probation.biz.adapter;

import com.epm.common.core.utils.JsonUtil;
import com.epm.probation.api.dto.notify.NotifyMessage;
import com.epm.probation.biz.config.NotifyProperties;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.common.message.Message;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * RocketMQ 投递实现
 *
 * <p>同步发送，只有 {@code SEND_OK} 才算投递成功——ACK 的含金量取决于
 * Broker 的刷盘与主从复制配置（生产：SYNC_FLUSH + SYNC_MASTER）；
 * 消息 key 用通知日志主键，消费端据此做幂等。
 */
@Slf4j
@Component
@AllArgsConstructor
@ConditionalOnProperty(prefix = "epm.notify", name = "mq-enabled", havingValue = "true")
public class MqNotifyPublisher implements INotifyPublisher {

    private final DefaultMQProducer notifyProducer;

    private final NotifyProperties properties;

    @Override
    public NotifyResult publish(Long notifyId, NotifyMessage message) {
        try {
            Message mqMessage = new Message(
                    properties.getTopic(),
                    message.channel(),
                    JsonUtil.toJson(message).getBytes(StandardCharsets.UTF_8));
            mqMessage.setKeys(String.valueOf(notifyId));
            SendResult sendResult = notifyProducer.send(mqMessage);
            if (sendResult != null && SendStatus.SEND_OK == sendResult.getSendStatus()) {
                return new NotifyResult(true, channelName(), null);
            }
            String status = sendResult == null ? "null" : String.valueOf(sendResult.getSendStatus());
            log.warn("MQ 未确认投递 notifyId={}, status={}", notifyId, status);
            return new NotifyResult(false, channelName(), "MQ 未确认：" + status);
        } catch (Exception e) {
            log.error("MQ 投递失败 notifyId={}", notifyId, e);
            String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return new NotifyResult(false, channelName(),
                    reason.length() > 300 ? reason.substring(0, 300) : reason);
        }
    }

    @Override
    public boolean mqEnabled() {
        return true;
    }

    @Override
    public String channelName() {
        return "MAIL_MQ";
    }
}
