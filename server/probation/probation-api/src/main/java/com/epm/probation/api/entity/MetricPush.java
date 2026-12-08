package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 参才渠道推送落地（模拟推送与真实渠道共用）
 */
@Data
@TableName("ep_metric_push")
@EqualsAndHashCode(callSuper = true)
public class MetricPush extends BaseEntity {

    @TableId
    private Long id;

    private String batchNo;

    private String empId;

    private String metricCode;

    private BigDecimal numValue;

    private String textValue;

    /**
     * 是否剔除 0否 1是
     */
    private Integer excluded;

    private LocalDate bizDate;
}
