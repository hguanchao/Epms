package com.epm.probation.biz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 通知投递配置
 *
 * <p>{@code mq-enabled=false}（默认）时走本地直发，不连接任何 MQ；
 * 打开后使用 RocketMQ 投递，失败由本地消息表补偿任务重投。
 */
@Data
@Component
@ConfigurationProperties(prefix = "epm.notify")
public class NotifyProperties {

    /**
     * 是否启用 MQ 投递
     */
    private boolean mqEnabled = false;

    /**
     * NameServer 地址，多个用分号分隔
     */
    private String nameServer = "127.0.0.1:9876";

    private String producerGroup = "epms-notify-producer";

    private String consumerGroup = "epms-notify-mail";

    private String topic = "epms-notify";

    /**
     * 同步发送超时（ms），超时视为投递失败，由补偿任务重投
     */
    private int sendTimeoutMs = 3000;

    /**
     * 最大重试次数，超过置死信
     */
    private int maxRetry = 3;
}
