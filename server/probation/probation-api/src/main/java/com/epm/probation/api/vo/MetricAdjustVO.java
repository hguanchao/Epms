package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 数据调整抽屉
 */
@Data
public class MetricAdjustVO {

    @Schema(description = "是否允许调整指标计算类数据")
    private Boolean editable;

    @Schema(description = "不可调整原因")
    private String editableReason;

    @Schema(description = "方案匹配时间，用于人工判断数据时效")
    private String matchTime;

    @Schema(description = "分组数据")
    private List<MetricAdjustGroupVO> groups;
}
