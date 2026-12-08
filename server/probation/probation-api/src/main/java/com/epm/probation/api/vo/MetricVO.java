package com.epm.probation.api.vo;

import com.epm.common.core.utils.DateUtil;
import com.epm.probation.api.enums.MetricTypeEnum;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 指标详情/列表项
 *
 * <p>枚举字段同时给出码值与中文名：前端列表直接展示 {@code xxxName}，
 * 编辑表单回填 {@code xxx}，不必再查一次字典。
 */
@Data
public class MetricVO {

    @Schema(description = "指标id（当前版行id）")
    private Long id;

    @Schema(description = "指标稳定标识，跨版本不变")
    private String configKey;

    @Schema(description = "版本号")
    private Integer version;

    @Schema(description = "分类id")
    private Long categoryId;

    @Schema(description = "分类名称")
    private String categoryName;

    @Schema(description = "指标类型：EVALUATION BONUS DEDUCTION")
    private MetricTypeEnum metricType;

    @Schema(description = "指标类型名称")
    private String metricTypeName;

    @Schema(description = "指标名称")
    private String metricName;

    @Schema(description = "指标说明")
    private String metricDesc;

    @Schema(description = "低分改进建议")
    private String improvementSuggestion;

    @Schema(description = "计分上限，等于规则最大分值")
    private Integer scoreCap;

    @Schema(description = "状态 1启用 0停用")
    private Integer status;

    @Schema(description = "被模板引用次数")
    private Integer refCount;

    @Schema(description = "得分规则")
    private List<MetricRuleVO> rules;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    private Date updateTime;
}
