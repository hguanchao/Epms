package com.epm.probation.api.dto.open;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 任职数据推送入参（基座 → 本系统）
 *
 * <p>必填项按设计 5.3.1：{@code assignRecordId}、{@code empId}、{@code startDate}、
 * {@code deptId}、{@code postStatus}。其余允许为空——基座字段缺失时按「不限制」处理，
 * 不能因为少一个职等就整条推送失败。
 *
 * <p>状态类字段收中文原值（{@code "试用期员工"}），转换由枚举层完成，接口不做枚举名约束。
 */
@Data
public class EmployeePushDTO {

    @Schema(description = "任职记录ID，幂等键")
    @NotBlank(message = "任职记录ID不能为空")
    @Size(max = 64, message = "任职记录ID不能超过64个字符")
    private String assignRecordId;

    @Schema(description = "员工ID")
    @NotBlank(message = "员工ID不能为空")
    @Size(max = 64, message = "员工ID不能超过64个字符")
    private String empId;

    @Schema(description = "员工姓名")
    @NotBlank(message = "员工姓名不能为空")
    @Size(max = 64, message = "员工姓名不能超过64个字符")
    private String empName;

    @Schema(description = "开始日期 yyyy-MM-dd，新增时即试用期开始日期")
    @NotNull(message = "开始日期不能为空")
    private LocalDate startDate;

    @Schema(description = "试用期结束日期 yyyy-MM-dd；试用期转正的预计转正时间取此值")
    private LocalDate probationEndDate;

    @Schema(description = "部门ID")
    @NotBlank(message = "部门ID不能为空")
    @Size(max = 64, message = "部门ID不能超过64个字符")
    private String deptId;

    @Schema(description = "部门名称")
    @NotBlank(message = "部门名称不能为空")
    @Size(max = 128, message = "部门名称不能超过128个字符")
    private String deptName;

    @Schema(description = "部门类别，如 门店/机动小组/片区")
    @Size(max = 32, message = "部门类别不能超过32个字符")
    private String deptCategory;

    @Schema(description = "岗位ID")
    @Size(max = 64, message = "岗位ID不能超过64个字符")
    private String positionId;

    @Schema(description = "岗位名称")
    @Size(max = 128, message = "岗位名称不能超过128个字符")
    private String positionName;

    @Schema(description = "职等 L1~L14")
    @Size(max = 16, message = "职等不能超过16个字符")
    private String jobLevel;

    @Schema(description = "用工类型，如 合同工/实习人员")
    @Size(max = 32, message = "用工类型不能超过32个字符")
    private String employmentType;

    @Schema(description = "岗位状态，如 试用期员工/正式员工/已过考核期实习生")
    @NotBlank(message = "岗位状态不能为空")
    @Size(max = 32, message = "岗位状态不能超过32个字符")
    private String postStatus;

    @Schema(description = "变动事件，如 入职/离职；为空表示常规变更")
    @Size(max = 32, message = "变动事件不能超过32个字符")
    private String changeEvent;

    @Schema(description = "管培生类型：一类/二类/三类")
    @Size(max = 32, message = "管培生类型不能超过32个字符")
    private String manageTraineeType;

    @Schema(description = "行政人员类别：行政人员/非行政人员")
    @Size(max = 32, message = "行政人员类别不能超过32个字符")
    private String adminStaffType;

    @Schema(description = "直属上级ID")
    @Size(max = 64, message = "直属上级ID不能超过64个字符")
    private String directLeaderId;

    @Schema(description = "直属上级名称")
    @Size(max = 64, message = "直属上级名称不能超过64个字符")
    private String directLeaderName;

    @Schema(description = "员工邮箱，用于祝贺信与到期预警（可选）")
    @Size(max = 128, message = "邮箱不能超过128个字符")
    private String email;
}
