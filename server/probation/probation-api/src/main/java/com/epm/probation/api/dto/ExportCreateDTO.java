package com.epm.probation.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * 创建导出任务请求
 */
@Data
public class ExportCreateDTO {

    @Schema(description = "EMPLOYEE_LIST/DEPARTMENT_STATS/ASSESSMENT_DETAIL", requiredMode = Schema.RequiredMode.REQUIRED)
    private String exportType;

    @Schema(description = "幂等键；同键24小时内返回首次任务")
    private String requestId;

    @Schema(description = "查询条件快照，字段与对应列表筛选一致")
    private Map<String, Object> query;
}
