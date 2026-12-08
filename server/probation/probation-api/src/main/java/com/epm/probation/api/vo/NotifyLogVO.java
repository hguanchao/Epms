package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 通知日志（管理端）
 */
@Data
public class NotifyLogVO {

    private Long id;

    private String dataId;

    @Schema(description = "1催办 2预警 3祝贺信")
    private Integer notifyType;

    private String notifyTypeName;

    private Date bizDate;

    private String receiverId;

    private String receiverName;

    private String channel;

    private String content;

    private Integer status;

    private String statusName;

    private String failReason;

    private Integer retryCount;

    private Date nextRetryTime;

    private Date sendTime;

    @Schema(description = "是否可人工重投：失败待重试/死信")
    private Boolean retryable;
}
