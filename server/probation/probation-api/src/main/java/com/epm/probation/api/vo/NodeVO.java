package com.epm.probation.api.vo;

import com.epm.probation.api.enums.CompleteModeEnum;
import com.epm.probation.api.enums.ExecutorTypeEnum;
import com.epm.probation.api.enums.NodeStatusEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.Date;

/**
 * 员工环节
 *
 * <p>{@code canConfirm} 是服务端算好的按钮显隐：前端不要自己拼
 * 「执行人 + 状态 + 开始时间」三个条件，否则与服务端二次校验的口径迟早会分叉。
 */
@Data
public class NodeVO {

    @Schema(description = "环节主键")
    private Long id;

    @Schema(description = "环节类型")
    private NodeTypeEnum nodeType;

    @Schema(description = "环节类型名称")
    private String nodeTypeName;

    @Schema(description = "环节顺序")
    private Integer seqNo;

    @Schema(description = "执行人类型")
    private ExecutorTypeEnum executorType;

    @Schema(description = "执行人类型名称")
    private String executorTypeName;

    @Schema(description = "执行人ID")
    private String executorId;

    @Schema(description = "执行人名称")
    private String executorName;

    @Schema(description = "开始日期")
    private LocalDate startDate;

    @Schema(description = "截止日期")
    private LocalDate endDate;

    @Schema(description = "状态")
    private NodeStatusEnum status;

    @Schema(description = "状态名称")
    private String statusName;

    @Schema(description = "完成时间")
    private Date completeTime;

    @Schema(description = "完成方式")
    private CompleteModeEnum completeMode;

    @Schema(description = "完成方式名称")
    private String completeModeName;

    @Schema(description = "当前登录人能否确认")
    private Boolean canConfirm;
}
