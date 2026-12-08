package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 数据调整抽屉的单个考核数据
 */
@Data
public class MetricAdjustItemVO {

    @Schema(description = "考核数据编码")
    private String metricCode;

    @Schema(description = "考核数据名称")
    private String metricName;

    @Schema(description = "数据类型 1数值 2文本")
    private Integer dataType;

    @Schema(description = "数据类型名称")
    private String dataTypeName;

    @Schema(description = "单位")
    private String unit;

    @Schema(description = "获取方式，仅供展示；不决定是否可调整")
    private String fetchMode;

    @Schema(description = "当前值，空值返回 null")
    private String currentValue;

    @Schema(description = "是否可编辑")
    private Boolean editable;

    @Schema(description = "关联内容标签，如 转正标准、指标计算、流程传值")
    private List<String> tags;

    @Schema(description = "文本类的预设候选值；数值类为空")
    private List<String> options;
}
