package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 批量调整中单条失败明细
 */
@Data
public class BatchAdjustFailureVO {

    @Schema(description = "员工数据ID")
    private String dataId;

    @Schema(description = "失败原因")
    private String reason;

    public BatchAdjustFailureVO() {
    }

    public BatchAdjustFailureVO(String dataId, String reason) {
        this.dataId = dataId;
        this.reason = reason;
    }
}
