package com.epm.probation.api.dto.ai;

import lombok.Data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 总结 Prompt 的 User Payload（四部分）【设计 4.9.2】
 *
 * <p>未推送的分类整体不呈现、不留空占位；名称原样引用不改写。
 */
@Data
public class AiSummaryPayload {

    /**
     * 员工信息
     */
    private EmployeeInfo employeeInfo;

    /**
     * 评估数据
     */
    private Evaluation evaluation;

    /**
     * 关键数据，按分类分组；无数据的分类不出现
     */
    private Map<String, List<MetricItem>> keyMetrics = new LinkedHashMap<>();

    /**
     * 转正标准
     */
    private List<StandardItem> promotionStandards;

    /**
     * 员工信息
     */
    @Data
    public static class EmployeeInfo {
        private String name;
        private String deptName;
        private String deptCategory;
        private String position;
    }

    /**
     * 评估数据
     */
    @Data
    public static class Evaluation {
        private String totalScore;
        private String scoreRule;
        private List<Item> items;
    }

    /**
     * 评估项：8 个字段
     */
    @Data
    public static class Item {
        private String type;
        private String name;
        private String description;
        private String dimension;
        private String weight;
        private String score;
        private String standard;
        private String improvementSuggestion;
    }

    /**
     * 关键数据项
     */
    @Data
    public static class MetricItem {
        private String name;
        private String description;
        private String value;
    }

    /**
     * 转正标准项
     */
    @Data
    public static class StandardItem {
        private String standard;
        private String achieved;
    }
}
