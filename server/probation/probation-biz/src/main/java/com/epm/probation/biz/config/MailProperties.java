package com.epm.probation.biz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 邮件通知配置
 *
 * <p>{@code enabled=false} 时不真正发信（本地/测试默认），避免误发；
 * SMTP 连接信息走 Spring 标准 {@code spring.mail.*}，由环境注入。
 */
@Data
@Component
@ConfigurationProperties(prefix = "epm.mail")
public class MailProperties {

    /**
     * 邮件通道开关
     */
    private boolean enabled = false;

    /**
     * 发件人地址；为空时取 spring.mail.username
     */
    private String from;

    /**
     * 发件人显示名
     */
    private String fromName = "EPMS 试用期管理";
}
