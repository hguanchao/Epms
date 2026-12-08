package com.epm.probation.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 评估模板入参
 *
 * <p>模板至少要有 1 个指标：空模板能保存成功，但方案引用它之后，
 * 员工匹配时无任何评估内容，直到汇算才暴露成一个得分为 0 的怪异档案。
 */
@Data
public class TemplateDTO {

    @Schema(description = "模板id，新增不传；传入表示基于当前版发布新版本")
    private Long id;

    @Schema(description = "模板分类id")
    @NotNull(message = "模板分类不能为空")
    private Long categoryId;

    @Schema(description = "模板名称，≤50 字")
    @NotBlank(message = "模板名称不能为空")
    @Size(max = 50, message = "模板名称不能超过50个字")
    private String templateName;

    @Schema(description = "项目说明，≤1000 字")
    @Size(max = 1000, message = "项目说明不能超过1000个字")
    private String description;

    @Schema(description = "环节配置，不传则默认添加目标确认与结果确认")
    @Valid
    private List<TemplateNodeDTO> nodes;

    @Schema(description = "评估内容")
    @NotEmpty(message = "请至少添加一个指标")
    @Valid
    private List<TemplateMetricDTO> metrics;
}
