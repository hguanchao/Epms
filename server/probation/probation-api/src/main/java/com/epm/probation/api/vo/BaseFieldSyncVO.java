package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 基座字段字典同步结果
 *
 * <p>{@code inserted + updated + unchanged} 恰好等于报文条数，每条报文都能落到其中一个分支；
 * {@code disabled} 是报文里缺席、因而被停用的历史字段，单独计数。基座侧可用它核对是否漏推。
 */
@Data
public class BaseFieldSyncVO {

    @Schema(description = "请求追踪号")
    private String requestId;

    @Schema(description = "报文条数")
    private Integer total;

    @Schema(description = "新增条数")
    private Integer inserted;

    @Schema(description = "更新条数")
    private Integer updated;

    @Schema(description = "无变化条数")
    private Integer unchanged;

    @Schema(description = "因本次报文缺席而停用的历史字段数")
    private Integer disabled;

    @Schema(description = "同步完成时间 yyyy-MM-dd HH:mm:ss")
    private String syncTime;
}
