package com.epm.probation.api.dto.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * AI 模型输出的内容结构【设计 5.3.8 结构化输出】
 *
 * <p>字段名与 Prompt 中的 JSON Schema 一一对应。用 {@code BeanOutputConverter} 转换，
 * 而不是 {@code .entity()}——后者拿不到 usage，无法做 token 记账。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AiSummaryContent {

    /**
     * 综合评价，≤55 字
     */
    private String overallComment;

    /**
     * 关键数据摘要，≤4 项
     */
    private List<String> keyMetricSummary;

    /**
     * 优势表现，2~3 条
     */
    private List<String> strengths;

    /**
     * 待改进项，2~3 条
     */
    private List<String> improvements;

    /**
     * AI 结论：通过 / 不通过（需与 ai_result 一致）
     */
    private String conclusion;
}
