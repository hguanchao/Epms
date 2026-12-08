package com.epm.probation.api.vo;

import lombok.Data;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 考核数据明细行
 */
@Data
public class MetricDetailVO {

    private String dataId;

    private String empName;

    private String deptName;

    private LocalDate expectedRegularDate;

    private Integer flowStatus;

    private Integer verifyStatus;

    /**
     * 动态列取值：metricCode → 展示值
     */
    private Map<String, Object> values = new LinkedHashMap<>();
}
