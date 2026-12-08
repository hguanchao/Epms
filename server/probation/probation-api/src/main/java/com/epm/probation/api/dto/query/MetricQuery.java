package com.epm.probation.api.dto.query;

import com.epm.common.jdbc.provider.Query;
import com.epm.probation.api.enums.MetricTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 指标分页查询条件
 *
 * <p>只查当前版：历史版本对用户不可见，列表里出现「同名多条」会让人无法选择。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MetricQuery extends Query {

    @Schema(description = "分类id")
    private Long categoryId;

    @Schema(description = "指标类型：EVALUATION BONUS DEDUCTION")
    private MetricTypeEnum metricType;

    @Schema(description = "指标名称，模糊匹配")
    private String metricName;

    @Schema(description = "状态 1启用 0停用")
    private Integer status;
}
