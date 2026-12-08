package com.epm.probation.api.vo;

import lombok.Data;

/**
 * 考核数据明细动态列
 */
@Data
public class MetricColumnVO {

    private String metricCode;

    private String metricName;

    /**
     * 1数值 2文本
     */
    private Integer dataType;

    private String unit;
}
