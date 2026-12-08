package com.epm.probation.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 模板分类入参
 */
@Data
public class TemplateCategoryDTO {

    @Schema(description = "分类id，新增不传")
    private Long id;

    @Schema(description = "父分类id，根节点传0或不传")
    private Long parentId;

    @Schema(description = "分类名称，同级唯一")
    @NotBlank(message = "分类名称不能为空")
    @Size(max = 20, message = "分类名称不能超过20个字")
    private String categoryName;

    @Schema(description = "同级排序，数值越小越靠前")
    private Integer sortNo;
}
