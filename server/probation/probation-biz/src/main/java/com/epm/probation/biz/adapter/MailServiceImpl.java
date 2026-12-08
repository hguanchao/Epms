package com.epm.probation.biz.adapter;

import com.epm.probation.biz.config.MailProperties;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * 邮件通道实现
 *
 * <p>JavaMailSender 用 {@link ObjectProvider} 懒取：未配置 {@code spring.mail.host}
 * 时 Spring 不会创建该 Bean，直接注入会导致整个服务启动失败。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailServiceImpl implements IMailService {

    private final MailProperties properties;

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Override
    public MailSendResult send(String to, String subject, String html) {
        if (!properties.isEnabled()) {
            log.info("邮件通道未启用（epm.mail.enabled=false），跳过发送 to={}, subject={}", to, subject);
            return MailSendResult.fail("邮件通道未启用");
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            log.warn("未配置 spring.mail.host，无法发送邮件 to={}", to);
            return MailSendResult.fail("SMTP 未配置");
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            String from = properties.getFrom() == null || properties.getFrom().isBlank()
                    ? null : properties.getFrom();
            if (from == null) {
                helper.setFrom("noreply@localhost");
            } else {
                helper.setFrom(from, properties.getFromName());
            }
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            sender.send(message);
            return MailSendResult.ok();
        } catch (Exception e) {
            log.error("邮件发送失败 to={}, subject={}", to, subject, e);
            String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return MailSendResult.fail(reason.length() > 400 ? reason.substring(0, 400) : reason);
        }
    }
}
