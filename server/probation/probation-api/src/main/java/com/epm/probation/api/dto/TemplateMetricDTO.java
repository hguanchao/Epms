package com.epm.probation.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 模板指标入参
 *
 * <p>权重只对评估项有值，加减分项传 null。是否必填由指标类型决定，
 * Bean Validation 表达不了跨字段约束，校验在服务层统一做。
 */
@Data
public class TemplateMetricDTO {

    @Schema(description = "指标当前版行id")
    @NotNull(message = "指标不能为空")
    private Long metricId;

    @Schema(description = "权重%，仅评估项有值，正整数")
    private BigDecimal weight;

    @Schema(description = "排序，常规区与加减分区各自独立")
    private Integer sortNo;
}
