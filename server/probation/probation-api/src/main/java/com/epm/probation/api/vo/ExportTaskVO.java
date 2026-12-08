package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 导出任务状态
 */
@Data
public class ExportTaskVO {

    @Schema(description = "任务编号")
    private String taskNo;

    @Schema(description = "1处理中 2成功 3失败")
    private Integer status;

    @Schema(description = "文件名")
    private String fileName;

    @Schema(description = "下载地址")
    private String fileUrl;

    @Schema(description = "失败原因")
    private String failReason;

    @Schema(description = "完成时间")
    private Date finishTime;

    @Schema(description = "文件过期时间")
    private Date expireTime;
}
