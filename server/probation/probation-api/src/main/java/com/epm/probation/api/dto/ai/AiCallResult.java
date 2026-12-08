package com.epm.probation.api.dto.ai;

/**
 * AI 网关调用结果
 *
 * @param content          模型返回的原始文本；失败时为 null
 * @param promptTokens     输入 token
 * @param completionTokens 输出 token
 * @param failReason       失败原因码，见 {@link com.epm.probation.api.enums.AiFailReasonEnum}；成功时为 null
 * @param message          失败说明
 */
public record AiCallResult(String content, Integer promptTokens, Integer completionTokens,
                           Integer failReason, String message) {

    /**
     * 调用成功
     *
     * @param content          返回文本
     * @param promptTokens     输入 token
     * @param completionTokens 输出 token
     * @return 调用结果
     */
    public static AiCallResult ok(String content, Integer promptTokens, Integer completionTokens) {
        return new AiCallResult(content, promptTokens, completionTokens, null, null);
    }

    /**
     * 调用失败
     *
     * @param failReason 失败原因码
     * @param message    失败说明
     * @return 调用结果
     */
    public static AiCallResult fail(Integer failReason, String message) {
        return new AiCallResult(null, null, null, failReason, message);
    }

    /**
     * 是否调用成功
     *
     * @return true 表示拿到模型文本
     */
    public boolean succeeded() {
        return failReason == null && content != null;
    }
}
