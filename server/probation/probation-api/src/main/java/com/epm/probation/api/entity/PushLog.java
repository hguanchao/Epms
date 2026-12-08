package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 任职推送受理与处理日志
 *
 * <p>{@code assignRecordId} 是幂等键：同一任职记录重复推送只受理一次，报文一致直接返回首次结果。
 * {@code payload} 留原始报文，出问题时不必让基座重推就能复现。
 */
@Data
@TableName("ep_push_log")
@EqualsAndHashCode(callSuper = true)
public class PushLog extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 任职记录ID，幂等键
     */
    private String assignRecordId;

    /**
     * 员工ID
     */
    private String empId;

    /**
     * 推送类型 1新增 2更新
     */
    private Integer pushType;

    /**
     * 原始推送报文
     */
    private String payload;

    /**
     * 状态 1待处理 2成功 3失败 4忽略
     */
    private Integer status;

    /**
     * 失败原因
     */
    private String failReason;

    /**
     * 人工重试次数
     */
    private Integer retryCount;

    /**
     * 受理时间
     */
    private Date receiveTime;

    /**
     * 处理完成时间
     */
    private Date processTime;
}
