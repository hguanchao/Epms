package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 评估表指标行（8 列中的指标列）
 *
 * <p>{@code resultText} 已由服务端拼好：多个考核数据时按「名称：值」用分号连接，
 * 无值统一显示破折号——前端不需要再判空。
 */
@Data
public class AssessmentMetricVO {

    @Schema(description = "序号")
    private Integer seqNo;

    @Schema(description = "指标名称")
    private String metricName;

    @Schema(description = "指标类型名称（性质标签）")
    private String metricTypeName;

    @Schema(description = "指标说明")
    private String metricDesc;

    @Schema(description = "计分规则文案")
    private String standardText;

    @Schema(description = "权重%，仅评估项有值")
    private BigDecimal weight;

    @Schema(description = "完成结果，无值时为 —")
    private String resultText;

    @Schema(description = "指标得分，未出分为空")
    private BigDecimal score;
}
