package com.epm.probation.api.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 考核数据明细筛选（首项方案必选）
 */
@Data
public class MetricDetailQuery {

    @Schema(description = "试用期方案版本行id，必选", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long schemeId;

    private Integer tab = 1;

    private String keyword;

    private String empId;

    private String deptId;

    private String deptCategory;

    private LocalDate expectedFrom;

    private LocalDate expectedTo;

    private List<Integer> flowStatuses;

    private List<Integer> verifyStatuses;

    private List<Integer> aiResults;

    private Integer pageNo = 1;

    private Integer pageSize = 30;
}
