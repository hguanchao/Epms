package com.epm.probation.api.dto;

import com.epm.probation.api.enums.MetricTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 指标配置入参
 *
 * <p>评估方式与计分方式这里**故意不开放**：需求 4.1 要求后台锁定
 * 「定量 + 自动计算」，从入参结构上就不给传，比在服务里判断后忽略更可靠。
 *
 * <p>{@code rules} 必须全量提交（新增至少 1 条、最多 10 条）。编辑时不允许
 * 「不传表示沿用旧规则」——那会让「清空规则」和「没改规则」无法区分。
 */
@Data
public class MetricDTO {

    @Schema(description = "指标id（编辑时传当前版的行id，新增不传）")
    private Long id;

    @Schema(description = "分类id")
    @NotNull(message = "指标分类不能为空")
    private Long categoryId;

    @Schema(description = "指标类型：EVALUATION评估项 BONUS加分项 DEDUCTION减分项")
    @NotNull(message = "指标类型不能为空")
    private MetricTypeEnum metricType;

    @Schema(description = "指标名称，系统内全局唯一")
    @NotBlank(message = "指标名称不能为空")
    @Size(max = 50, message = "指标名称不能超过50个字")
    private String metricName;

    @Schema(description = "指标说明")
    @Size(max = 1000, message = "指标说明不能超过1000个字")
    private String metricDesc;

    @Schema(description = "低分改进建议，AI 总结的取值来源")
    @Size(max = 1000, message = "改进建议不能超过1000个字")
    private String improvementSuggestion;

    @Schema(description = "得分规则，至少1条、最多10条")
    @NotEmpty(message = "至少配置1条得分规则")
    @Size(max = 10, message = "得分规则最多10条")
    @Valid
    private List<MetricRuleDTO> rules;
}
