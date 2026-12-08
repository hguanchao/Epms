package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 评估表项目分组
 *
 * <p>按指标分类分组，分组权重为组内评估项权重之和（加分/减分项无权重，不参与合计）。
 * 移动端按项目纵向展开，PC 端在同一张大表里以分组合并单元格展示，都从这一层取数。
 */
@Data
public class AssessmentProjectVO {

    @Schema(description = "项目名称（指标分类）")
    private String projectName;

    @Schema(description = "项目权重合计")
    private BigDecimal weight;

    @Schema(description = "指标列表")
    private List<AssessmentMetricVO> metrics;
}
