package com.epm.probation.api.dto;

import com.epm.probation.api.enums.SatisfyModeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 指标得分规则入参
 *
 * <p>分值 0~999：0 分是合法值（用于「达到即不加分」的兜底规则），
 * 负数没有业务含义，超过 999 会突破计分上限的存储约定。
 */
@Data
public class MetricRuleDTO {

    @Schema(description = "规则序号，从1开始，序号小的优先命中")
    @NotNull(message = "规则序号不能为空")
    @Min(value = 1, message = "规则序号从1开始")
    private Integer ruleSeq;

    @Schema(description = "满足方式：ALL全部（且） ANY任一（或）")
    @NotNull(message = "满足方式不能为空")
    private SatisfyModeEnum satisfyMode;

    @Schema(description = "该规则得分，0~999")
    @NotNull(message = "规则得分不能为空")
    @Min(value = 0, message = "规则得分不能小于0")
    @Max(value = 999, message = "规则得分不能超过999")
    private Integer score;

    @Schema(description = "条件列表，至少1条")
    @NotEmpty(message = "每条规则至少配置1个条件")
    @Size(max = 20, message = "单条规则的条件不能超过20个")
    @Valid
    private List<MetricCondDTO> conds;
}
