package com.epm.probation.api.dto.channel;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 参才渠道推送的一条指标数据
 *
 * <p>渠道契约（QD-29）未定稿前的通用载体：一条记录 = 某员工某指标在某业务日的取值。
 * 数值指标填 {@code numValue}，文本指标填 {@code textValue}；剔除名单用
 * {@code excluded=true} 表达（对应"不考核"语义）。
 */
@Data
public class ParticipantMetricRecord {

    private String empId;

    private String metricCode;

    private BigDecimal numValue;

    private String textValue;

    /**
     * 是否剔除（不考核）
     */
    private Boolean excluded = false;

    private LocalDate bizDate;
}
