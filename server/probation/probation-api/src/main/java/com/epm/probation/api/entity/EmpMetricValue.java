package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 试用期员工考核数据（40 项长表）
 *
 * <p>「有值」与「取到空值」是两件事：{@code hasValue=0} 表示上游明确返回空，
 * 上游当日未返回时不动原值（设计 4.4.3 第 4 点）。
 */
@Data
@TableName("ep_emp_metric_value")
@EqualsAndHashCode(callSuper = true)
public class EmpMetricValue extends BaseEntity {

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
     * 数值类取值
     */
    private BigDecimal numValue;

    /**
     * 文本类取值，含「不考核」
     */
    private String textValue;

    /**
     * 1有值 0空值
     */
    private Integer hasValue;

    /**
     * 1同步 2人工调整
     */
    private Integer valueSource;

    /**
     * 数据期间 yyyy-MM / yyyy-MM-dd
     */
    private String dataPeriod;
}
