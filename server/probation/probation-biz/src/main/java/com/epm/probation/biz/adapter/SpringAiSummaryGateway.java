package com.epm.probation.biz.adapter;

import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.ai.AiCallResult;
import com.epm.probation.api.enums.AiFailReasonEnum;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

import java.net.SocketTimeoutException;

/**
 * AI 总结网关 - Spring AI 实现【设计 5.3.8】
 *
 * <p>仅在 {@code epm.ai.enabled=true} 时注册。未配置或关闭时由
 * {@code NoopAiSummaryGateway} 兜底，服务启动不依赖模型可用性（QD-08）。
 *
 * <p>异常映射全部收在这里：业务侧只看到失败原因枚举，不认识 Spring AI 的异常类型。
 * Spring AI 2.x 已移除设计文档举例的 {@code TransientAiException}，改用
 * Spring Web 的 HTTP/资源异常类做等价映射。
 */
@Slf4j
@AllArgsConstructor
@Component
@ConditionalOnProperty(prefix = "epm.ai", name = "enabled", havingValue = "true")
public class SpringAiSummaryGateway implements IAiSummaryGateway {

    private static final int MESSAGE_MAX_LENGTH = 300;

    private final ChatClient.Builder chatClientBuilder;

    @Override
    public AiCallResult summarize(String systemPrompt, String userPayload) {
        try {
            ChatClient chatClient = chatClientBuilder.build();
            ChatResponse response = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPayload)
                    .call()
                    .chatResponse();
            if (response == null || response.getResult() == null
                    || response.getResult().getOutput() == null) {
                return AiCallResult.fail(AiFailReasonEnum.MODEL_UNAVAILABLE.getCode(), "模型返回为空");
            }
            String content = response.getResult().getOutput().getText();
            if (StrUtil.isBlank(content)) {
                return AiCallResult.fail(AiFailReasonEnum.MODEL_UNAVAILABLE.getCode(), "模型返回文本为空");
            }
            Usage usage = response.getMetadata() == null ? null : response.getMetadata().getUsage();
            return AiCallResult.ok(content,
                    usage == null ? null : usage.getPromptTokens(),
                    usage == null ? null : usage.getCompletionTokens());
        } catch (Exception e) {
            return AiCallResult.fail(reasonOf(e), messageOf(e));
        }
    }

    /**
     * 异常到失败原因的映射
     *
     * @param e 异常
     * @return 失败原因码
     */
    private Integer reasonOf(Exception e) {
        Throwable cause = e;
        // 代理层常把根因包一层，向上找两层的超时与限流
        for (int i = 0; i < 3 && cause != null; i++) {
            if (cause instanceof SocketTimeoutException
                    || (cause instanceof RestClientException && cause.getMessage() != null
                    && cause.getMessage().contains("timeout"))) {
                return AiFailReasonEnum.MODEL_TIMEOUT.getCode();
            }
            if (cause instanceof HttpServerErrorException
                    || cause instanceof HttpClientErrorException
                    || cause instanceof ResourceAccessException) {
                return AiFailReasonEnum.MODEL_UNAVAILABLE.getCode();
            }
            cause = cause.getCause();
        }
        return AiFailReasonEnum.MODEL_UNAVAILABLE.getCode();
    }

    /**
     * 压缩异常说明
     *
     * @param e 异常
     * @return 简短说明
     */
    private String messageOf(Exception e) {
        String message = e.getClass().getSimpleName()
                + (e.getMessage() == null ? "" : ": " + e.getMessage());
        log.warn("AI 模型调用失败 {}", message);
        return message.length() <= MESSAGE_MAX_LENGTH ? message : message.substring(0, MESSAGE_MAX_LENGTH);
    }
}
