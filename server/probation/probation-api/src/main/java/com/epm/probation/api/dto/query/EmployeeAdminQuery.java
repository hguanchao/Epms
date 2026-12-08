package com.epm.probation.api.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 管理端试用期员工列表查询【需求 6.1】
 *
 * <p>13 项筛选 + 4 tab，字段与页面一一对应。空值一律不参与条件，
 * 前端不要把「全部」传成空字符串否则会被当成筛选值。
 */
@Data
public class EmployeeAdminQuery {

    /**
     * tab：1试用中 2已通过 3未通过 4全部
     */
    @Schema(description = "tab：1试用中 2已通过 3未通过 4全部")
    private Integer tab = 1;

    @Schema(description = "姓名/工号模糊")
    private String keyword;

    @Schema(description = "员工ID精确")
    private String empId;

    @Schema(description = "方案版本行id")
    private Long schemeId;

    @Schema(description = "方案类型 1试用期转正 2实习生")
    private Integer schemeType;

    @Schema(description = "部门ID，含子树由服务端展开")
    private String deptId;

    @Schema(description = "部门类别")
    private String deptCategory;

    @Schema(description = "试用期开始起")
    private LocalDate startDateFrom;

    @Schema(description = "试用期开始止")
    private LocalDate startDateTo;

    @Schema(description = "预计转正起")
    private LocalDate expectedFrom;

    @Schema(description = "预计转正止")
    private LocalDate expectedTo;

    @Schema(description = "流程状态，多选")
    private List<Integer> flowStatuses;

    @Schema(description = "评估状态，多选")
    private List<Integer> assessmentStatuses;

    @Schema(description = "AI 评估结果，多选")
    private List<Integer> aiResults;

    @Schema(description = "试用期状态，tab=4 时可用")
    private List<Integer> probationStatuses;

    @Schema(description = "页码，从 1 开始")
    private Integer pageNo = 1;

    @Schema(description = "每页条数，默认 30，上限 200")
    private Integer pageSize = 30;

    @Schema(description = "排序字段：expected/apply/update")
    private String orderBy = "expected";
}
