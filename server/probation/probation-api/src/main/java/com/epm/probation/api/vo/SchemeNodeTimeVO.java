package com.epm.probation.api.vo;

import com.epm.probation.api.enums.NodeTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 节点时间
 */
@Data
public class SchemeNodeTimeVO {

    @Schema(description = "环节类型")
    private NodeTypeEnum nodeType;

    @Schema(description = "环节类型名称")
    private String nodeTypeName;

    @Schema(description = "基准 1入职日期 2预计转正日期")
    private Integer offsetBase;

    @Schema(description = "开始偏移天数")
    private Integer startOffset;

    @Schema(description = "截止偏移天数")
    private Integer endOffset;

    @Schema(description = "截止前是否每日催办")
    private Integer remindEnabled;
}
