package com.epm.probation.biz.adapter;

import com.epm.probation.api.dto.ai.AiCallResult;

/**
 * AI 模型调用网关
 *
 * <p>唯一出站边界：Spring AI 的异常类型、超时、重试策略都在实现内封装成
 * {@link AiCallResult}，业务侧只判断失败原因枚举。换模型/换框架只换实现，
 * 组装、校验与兜底规则都不动【ADR-09、QD-08】。
 */
public interface IAiSummaryGateway {

    /**
     * 调用模型生成总结
     *
     * <p>任何异常都在网关内转成失败结果，不向上抛。
     *
     * @param systemPrompt 系统提示词
     * @param userPayload  用户 Prompt（JSON 四部分）
     * @return 调用结果
     */
    AiCallResult summarize(String systemPrompt, String userPayload);
}
