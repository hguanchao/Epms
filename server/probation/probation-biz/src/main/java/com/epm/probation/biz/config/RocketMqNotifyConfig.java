package com.epm.probation.biz.config;

import com.epm.probation.biz.adapter.NotifyMailConsumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RocketMQ 通知投递配置
 *
 * <p>仅在 {@code epm.notify.mq-enabled=true} 时注册，未部署 MQ 的环境不受影响。
 * 不引入 rocketmq-spring-boot-starter，避免自动配置在无 NameServer 时阻塞启动；
 * 生产者/消费者由本类显式创建并按需 start。
 *
 * <p>Broker 侧可靠性要求（生产）：{@code flushDiskType=SYNC_FLUSH}、
 * {@code brokerRole=SYNC_MASTER}——否则 SEND_OK 只代表进内存，宕机仍会丢。
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "epm.notify", name = "mq-enabled", havingValue = "true")
public class RocketMqNotifyConfig {

    private final NotifyProperties properties;

    @Bean(destroyMethod = "shutdown")
    public DefaultMQProducer notifyProducer() throws MQClientException {
        DefaultMQProducer producer = new DefaultMQProducer(properties.getProducerGroup());
        producer.setNamesrvAddr(properties.getNameServer());
        producer.setSendMsgTimeout(properties.getSendTimeoutMs());
        // 同步发送失败重试次数：与本地消息表补偿叠加，这里只兜网络抖动
        producer.setRetryTimesWhenSendFailed(2);
        producer.start();
        log.info("通知 MQ 生产者已启动 group={}, namesrv={}",
                properties.getProducerGroup(), properties.getNameServer());
        return producer;
    }

    @Bean(destroyMethod = "shutdown")
    public DefaultMQPushConsumer notifyMailConsumerBean(NotifyMailConsumer listener)
            throws MQClientException {
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(properties.getConsumerGroup());
        consumer.setNamesrvAddr(properties.getNameServer());
        consumer.subscribe(properties.getTopic(), "*");
        consumer.registerMessageListener(listener);
        consumer.setConsumeThreadMin(2);
        consumer.setConsumeThreadMax(5);
        consumer.start();
        log.info("通知 MQ 消费者已启动 group={}, topic={}",
                properties.getConsumerGroup(), properties.getTopic());
        return consumer;
    }
}
