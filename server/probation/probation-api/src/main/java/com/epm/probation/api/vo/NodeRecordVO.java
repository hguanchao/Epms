package com.epm.probation.api.vo;

import com.epm.probation.api.enums.NodeActionEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 流程记录（时间轴）
 */
@Data
public class NodeRecordVO {

    @Schema(description = "环节类型")
    private NodeTypeEnum nodeType;

    @Schema(description = "环节类型名称")
    private String nodeTypeName;

    @Schema(description = "动作")
    private NodeActionEnum actionType;

    @Schema(description = "动作名称")
    private String actionTypeName;

    @Schema(description = "操作人名称")
    private String operatorName;

    @Schema(description = "操作时间")
    private Date operateTime;

    @Schema(description = "备注")
    private String remark;
}
