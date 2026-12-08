package com.epm.probation.api.vo;

import com.epm.common.core.utils.DateUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 模板详情/列表项
 */
@Data
public class TemplateVO {

    @Schema(description = "模板id（当前版行id）")
    private Long id;

    @Schema(description = "模板稳定标识，跨版本不变")
    private String configKey;

    @Schema(description = "版本号")
    private Integer version;

    @Schema(description = "模板编码，系统自动生成")
    private String templateCode;

    @Schema(description = "模板分类id")
    private Long categoryId;

    @Schema(description = "模板分类名称")
    private String categoryName;

    @Schema(description = "模板名称")
    private String templateName;

    @Schema(description = "项目说明")
    private String description;

    @Schema(description = "状态 1启用 0停用")
    private Integer status;

    @Schema(description = "被方案引用次数")
    private Integer refCount;

    @Schema(description = "评估项权重合计，调用方不必自行累加")
    private BigDecimal weightTotal;

    @Schema(description = "环节配置")
    private List<TemplateNodeVO> nodes;

    @Schema(description = "评估内容")
    private List<TemplateMetricVO> metrics;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    private Date updateTime;
}
