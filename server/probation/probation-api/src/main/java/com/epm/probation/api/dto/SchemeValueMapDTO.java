package com.epm.probation.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 流程传值映射入参
 */
@Data
public class SchemeValueMapDTO {

    @Schema(description = "考核数据编码")
    @NotBlank(message = "传值考核数据不能为空")
    private String metricCode;

    @Schema(description = "基座字段标识，必须来自字段字典")
    @NotBlank(message = "基座字段不能为空")
    @Size(max = 64, message = "基座字段标识不能超过64个字符")
    private String baseFieldKey;

    @Schema(description = "基座字段名称，传了字典以外的取值会被字典覆盖")
    @Size(max = 128, message = "基座字段名称不能超过128个字符")
    private String baseFieldName;

    @Schema(description = "排序")
    private Integer sortNo;
}
