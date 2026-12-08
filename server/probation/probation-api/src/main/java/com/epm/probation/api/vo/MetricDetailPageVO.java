package com.epm.probation.api.vo;

import lombok.Data;

import java.util.List;

/**
 * 考核数据明细分页结果
 */
@Data
public class MetricDetailPageVO {

    private List<MetricColumnVO> columns;

    private List<MetricDetailVO> rows;

    private long total;

    private int pageNo;

    private int pageSize;
}
