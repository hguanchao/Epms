package com.epm.probation.api.dto;

import com.epm.probation.api.enums.CompareOperatorEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 转正标准条件入参
 */
@Data
public class SchemeStandardCondDTO {

    @Schema(description = "条件序号，同一标准内从 1 开始")
    @NotNull(message = "条件序号不能为空")
    private Integer condSeq;

    @Schema(description = "考核数据编码")
    @NotBlank(message = "考核数据不能为空")
    private String metricCode;

    @Schema(description = "比较符：GT/GE/LT/LE/EQ/NE 为数值，TEXT_EQ/TEXT_NE 为文本")
    @NotNull(message = "规则的比较符不能为空")
    private CompareOperatorEnum operator;

    @Schema(description = "数值阈值，数值类比较符必填")
    private BigDecimal thresholdNum;

    @Schema(description = "文本阈值，文本类比较符必填")
    @Size(max = 128, message = "文本条件值不能超过128个字")
    private String thresholdText;
}
