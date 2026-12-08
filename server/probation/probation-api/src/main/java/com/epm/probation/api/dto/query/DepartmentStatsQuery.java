package com.epm.probation.api.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 部门情况统计筛选
 */
@Data
public class DepartmentStatsQuery {

    @Schema(description = "预计转正时间起；默认近3个月")
    private LocalDate expectedFrom;

    @Schema(description = "预计转正时间止")
    private LocalDate expectedTo;

    @Schema(description = "部门类别")
    private String deptCategory;

    @Schema(description = "部门树状复选")
    private List<String> deptIds;
}
