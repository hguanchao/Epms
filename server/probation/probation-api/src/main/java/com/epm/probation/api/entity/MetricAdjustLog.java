package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 考核数据调整日志
 *
 * <p>留存 ≥1 年，页面不展示；每次保存按数据项逐条记录，允许空值两侧都为 null 的置空记录。
 */
@Data
@TableName("ep_metric_adjust_log")
@EqualsAndHashCode(callSuper = true)
public class MetricAdjustLog extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 数据ID
     */
    private String dataId;

    /**
     * 考核数据编码
     */
    private String metricCode;

    /**
     * 考核数据名称快照
     */
    private String metricName;

    /**
     * 调整前数值
     */
    private BigDecimal oldNumValue;

    /**
     * 调整前文本
     */
    private String oldTextValue;

    /**
     * 调整后数值
     */
    private BigDecimal newNumValue;

    /**
     * 调整后文本
     */
    private String newTextValue;

    /**
     * 调整原因
     */
    private String adjustReason;

    /**
     * 操作人ID
     */
    private String operatorId;

    /**
     * 操作人名称
     */
    private String operatorName;

    /**
     * 调整时间
     */
    private Date adjustTime;
}
