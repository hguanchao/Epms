package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 流程传值映射
 */
@Data
public class SchemeValueMapVO {

    @Schema(description = "考核数据编码")
    private String metricCode;

    @Schema(description = "考核数据名称")
    private String metricName;

    @Schema(description = "基座字段标识")
    private String baseFieldKey;

    @Schema(description = "基座字段名称")
    private String baseFieldName;

    @Schema(description = "排序")
    private Integer sortNo;
}
