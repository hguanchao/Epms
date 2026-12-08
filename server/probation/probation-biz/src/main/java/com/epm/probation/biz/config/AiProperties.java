package com.epm.probation.biz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 总结配置
 *
 * <p>模型地址与密钥走 Spring AI 自带的 {@code spring.ai.openai.*} 环境变量注入，
 * 这里只放业务侧开关、模型标识与 Prompt 版本，避免把密钥读进业务代码。
 */
@Data
@Component
@ConfigurationProperties(prefix = "epm.ai")
public class AiProperties {

    /**
     * 是否启用模型总结；关闭时只算 AI 评估结果、总结状态写「不涉及」
     */
    private boolean enabled = false;

    /**
     * 模型标识，写入 ep_emp_ai_summary.model_code
     */
    private String modelCode = "deepseek-chat";

    /**
     * Prompt 模板版本，外置资源 prompts/ai-summary/system-v{n}.st
     */
    private String promptVersion = "v1";
}
