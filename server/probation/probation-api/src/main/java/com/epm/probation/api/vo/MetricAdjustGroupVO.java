package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 数据调整抽屉的分组
 *
 * <p>同一考核数据只出现在一个分组里，多来源以 {@link MetricAdjustItemVO#getTags()} 并列展示。
 */
@Data
public class MetricAdjustGroupVO {

    @Schema(description = "来源分组：2转正标准 1指标计算 4流程传值")
    private Integer sourceType;

    @Schema(description = "分组名称")
    private String sourceTypeName;

    @Schema(description = "组内数据，按方案匹配时固化的先后顺序")
    private List<MetricAdjustItemVO> items;
}
