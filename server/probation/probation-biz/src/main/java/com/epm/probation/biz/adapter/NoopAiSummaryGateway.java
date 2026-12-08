package com.epm.probation.biz.adapter;

import com.epm.probation.api.dto.ai.AiCallResult;
import com.epm.probation.api.enums.AiFailReasonEnum;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * AI 总结网关 - 空实现
 *
 * <p>{@code epm.ai.enabled=false}（默认）时注册。返回「模型不可用」让服务走规则兜底，
 * 服务启动不依赖模型配置——这是 QD-08 供应商未定期间能先跑通链路的关键。
 */
@Order(2000)
@Component
@ConditionalOnProperty(prefix = "epm.ai", name = "enabled", havingValue = "false", matchIfMissing = true)
public class NoopAiSummaryGateway implements IAiSummaryGateway {

    @Override
    public AiCallResult summarize(String systemPrompt, String userPayload) {
        return AiCallResult.fail(AiFailReasonEnum.MODEL_UNAVAILABLE.getCode(), "AI 总结未启用");
    }
}
