package com.epm.probation.api.dto.open;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 基座转正状态回传报文【设计 5.3.2】
 */
@Data
public class FlowCallbackDTO {

    @Schema(description = "数据ID，为空时按员工ID定位")
    private String dataId;

    @Schema(description = "基座员工ID")
    @NotBlank(message = "员工ID不能为空")
    private String empId;

    @Schema(description = "基座单据编码")
    private String billCode;

    @Schema(description = "基座单据ID")
    private String billId;

    @Schema(description = "流程状态枚举名，如 APPROVING")
    @NotBlank(message = "流程状态不能为空")
    private String flowStatus;

    @Schema(description = "状态发生时间 yyyy-MM-dd HH:mm:ss")
    private String occurTime;
}
