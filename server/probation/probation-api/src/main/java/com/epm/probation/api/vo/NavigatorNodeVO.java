package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

/**
 * 人员调整面板的环节行
 */
@Data
public class NavigatorNodeVO {

    @Schema(description = "环节主键")
    private Long nodeId;

    @Schema(description = "1目标确认 2结果确认")
    private Integer nodeType;

    private String nodeTypeName;

    @Schema(description = "1待开始 2进行中 3已超期 4已完成 5已终止")
    private Integer status;

    private String statusName;

    private LocalDate startDate;

    private LocalDate endDate;

    private String executorId;

    private String executorName;

    @Schema(description = "是否允许改派：非终态环节且员工状态允许（口径与保存校验一致）")
    private Boolean editable;
}
