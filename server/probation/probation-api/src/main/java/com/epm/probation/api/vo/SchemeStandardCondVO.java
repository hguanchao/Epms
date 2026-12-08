package com.epm.probation.api.vo;

import com.epm.probation.api.enums.CompareOperatorEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 标准条件
 */
@Data
public class SchemeStandardCondVO {

    @Schema(description = "条件序号")
    private Integer condSeq;

    @Schema(description = "考核数据编码")
    private String metricCode;

    @Schema(description = "考核数据名称，字典未导入时回退为编码")
    private String metricName;

    @Schema(description = "比较符")
    private CompareOperatorEnum operator;

    @Schema(description = "比较符符号，如 ≥")
    private String operatorSymbol;

    @Schema(description = "数值阈值")
    private BigDecimal thresholdNum;

    @Schema(description = "文本阈值")
    private String thresholdText;
}
