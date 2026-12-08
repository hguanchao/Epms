package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 任职推送受理结果
 *
 * <p>当前为同步处理：返回时 {@code status} 已是终态（成功/忽略/失败）。
 * 将来若改成受理即返回、后台处理，这里会回到「待处理」并由结果查询接口跟进，
 * 字段不变。
 */
@Data
public class PushAcceptVO {

    @Schema(description = "请求追踪号")
    private String requestId;

    @Schema(description = "任职记录ID")
    private String assignRecordId;

    @Schema(description = "数据ID，忽略时为空")
    private String dataId;

    @Schema(description = "是否已受理")
    private boolean accepted;

    @Schema(description = "处理状态：SUCCESS/IGNORED/FAILED/PENDING")
    private String status;

    @Schema(description = "处理状态中文名")
    private String statusName;

    @Schema(description = "忽略或失败原因")
    private String message;
}
