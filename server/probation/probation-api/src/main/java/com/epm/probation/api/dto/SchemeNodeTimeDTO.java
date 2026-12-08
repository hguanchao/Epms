package com.epm.probation.api.dto;

import com.epm.probation.api.enums.NodeTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 节点时间入参
 *
 * <p>基准不在这里传：目标确认恒以入职日期为基准、结果确认恒以预计转正日期为基准，
 * 由环节类型决定。允许前端传基准只会多一种配错的可能。
 */
@Data
public class SchemeNodeTimeDTO {

    @Schema(description = "环节类型：TARGET_CONFIRM / RESULT_CONFIRM")
    @NotNull(message = "环节类型不能为空")
    private NodeTypeEnum nodeType;

    @Schema(description = "开始偏移天数，0 及正整数")
    @NotNull(message = "开始时间不能为空")
    @Min(value = 0, message = "开始时间不能小于0")
    private Integer startOffset;

    @Schema(description = "截止偏移天数，0 及正整数")
    @NotNull(message = "截止时间不能为空")
    @Min(value = 0, message = "截止时间不能小于0")
    private Integer endOffset;

    @Schema(description = "截止前是否每日催办，默认开启")
    private Integer remindEnabled;
}
