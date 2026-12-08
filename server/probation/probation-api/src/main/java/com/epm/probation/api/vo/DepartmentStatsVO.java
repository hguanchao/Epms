package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 部门情况统计节点（扁平树，前端按 parentId 组装）
 */
@Data
public class DepartmentStatsVO {

    private String deptId;

    private String deptName;

    private String parentDeptId;

    private Integer deptLevel;

    @Schema(description = "试用期员工数")
    private int total;

    private int passed;

    private int failed;

    private int aiPassed;

    private int aiFailed;

    @Schema(description = "AI建议一致率；分母为0显示 -")
    private String aiConsistencyRate;

    private int dueSoon;

    private int overdueNotLaunched;

    private int overdueNotRegular;

    private int schemeError;

    /**
     * SQL 聚合用：一致数
     */
    private int consistent;

    /**
     * SQL 聚合用：不一致数
     */
    private int inconsistent;
}
