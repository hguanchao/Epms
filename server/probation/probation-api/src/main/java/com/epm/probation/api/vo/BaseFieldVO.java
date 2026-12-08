package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 基座转正表单字段
 */
@Data
public class BaseFieldVO {

    @Schema(description = "基座字段标识")
    private String fieldKey;

    @Schema(description = "字段名称")
    private String fieldName;

    @Schema(description = "数据类型 1数值 2文本 3日期")
    private Integer dataType;

    @Schema(description = "展示排序")
    private Integer sortNo;
}
