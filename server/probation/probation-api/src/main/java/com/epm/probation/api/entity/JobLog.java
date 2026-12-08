package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.util.Date;

/**
 * 任务执行日志
 *
 * <p>唯一键 {@code (task_code, biz_date, data_id)} 就是任务的幂等键：
 * 同一任务同一天同一数据重复执行时走 upsert，不会堆出多行，也不会把
 * 「已处理」误判成「未处理」。批次级汇总记录的 {@code dataId} 写空串。
 */
@Data
@TableName("ep_job_log")
@EqualsAndHashCode(callSuper = true)
public class JobLog extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 任务编码，与 {@code @XxlJob} 的 handler 名一致
     */
    private String taskCode;

    /**
     * 业务日期
     */
    private LocalDate bizDate;

    /**
     * 数据ID，批次级汇总写空串
     */
    private String dataId;

    /**
     * 状态 1成功 2失败 3跳过
     */
    private Integer status;

    /**
     * 失败原因
     */
    private String failReason;

    /**
     * 耗时 ms
     */
    private Integer costMs;

    /**
     * 开始时间
     */
    private Date startTime;

    /**
     * 结束时间
     */
    private Date endTime;
}
