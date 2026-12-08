package com.epm.probation.api.dto;

import com.epm.probation.api.enums.CompareOperatorEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 指标规则条件入参
 *
 * <p>数值阈值与文本阈值二选一：数值类比较符必须传 {@code thresholdNum}，
 * 文本类必须传 {@code thresholdText}。这条不是 Bean Validation 能表达的
 * 跨字段约束，由服务层校验——漏掉会让汇算把文本条件和数值比较混在一起。
 */
@Data
public class MetricCondDTO {

    @Schema(description = "条件序号，从1开始")
    @NotNull(message = "条件序号不能为空")
    @Min(value = 1, message = "条件序号从1开始")
    private Integer condSeq;

    @Schema(description = "考核数据编码，取自考核数据口径字典")
    @NotBlank(message = "考核数据不能为空")
    private String metricCode;

    @Schema(description = "比较符：GT GE LT LE EQ NE 用于数值；TEXT_EQ TEXT_NE 用于文本")
    @NotNull(message = "比较符不能为空")
    private CompareOperatorEnum operator;

    @Schema(description = "数值阈值，数值类比较符必填")
    private BigDecimal thresholdNum;

    @Schema(description = "文本阈值，文本类比较符必填")
    @Size(max = 128, message = "文本条件值不能超过128个字")
    private String thresholdText;
}
