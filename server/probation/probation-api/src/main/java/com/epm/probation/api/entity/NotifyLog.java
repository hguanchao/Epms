package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 通知发送记录
 */
@Data
@TableName("ep_notify_log")
@EqualsAndHashCode(callSuper = true)
public class NotifyLog extends BaseEntity {

    @TableId
    private Long id;

    private String dataId;

    /**
     * 1催办 2预警 3祝贺信
     */
    private Integer notifyType;

    private Date bizDate;

    private String receiverId;

    private String receiverName;

    private String channel;

    private String content;

    /**
     * 0待投递 1成功 2失败待重试 3死信 4已投递待消费（见 NotifyStatusConst）
     */
    private Integer status;

    private String failReason;

    /**
     * 已重试次数
     */
    private Integer retryCount;

    /**
     * 下次重试时间（补偿任务扫描条件）
     */
    private Date nextRetryTime;

    /**
     * 投递消息快照（NotifyMessage JSON），补偿与人工重投时还原
     */
    private String payload;

    private Date sendTime;
}
