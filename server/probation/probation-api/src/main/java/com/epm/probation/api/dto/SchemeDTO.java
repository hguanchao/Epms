package com.epm.probation.api.dto;

import com.epm.probation.api.enums.NavigatorModeEnum;
import com.epm.probation.api.enums.NavigatorTypeEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 试用期方案入参
 *
 * <p>跨字段联动（类型与转正时间、领航员组合、事项与模板、AI 开关与标准）
 * 无法用注解表达，统一由 {@code SchemeRuleChecker} 收集后一次返回。
 */
@Data
public class SchemeDTO {

    @Schema(description = "方案id，新增不传；传入表示基于当前版发布新版本")
    private Long id;

    @Schema(description = "方案名称，≤50 字")
    @NotBlank(message = "方案名称不能为空")
    @Size(max = 50, message = "方案名称不能超过50个字")
    private String schemeName;

    @Schema(description = "说明，≤200 字")
    @Size(max = 200, message = "说明不能超过200个字")
    private String description;

    @Schema(description = "方案类型：PROBATION 试用期转正 / INTERN 实习生通过考核期")
    @NotNull(message = "方案类型不能为空")
    private SchemeTypeEnum schemeType;

    @Schema(description = "优先级，正整数，数值越大越先匹配")
    @NotNull(message = "优先级不能为空")
    @Min(value = 1, message = "优先级必须大于0")
    private Integer priority;

    @Schema(description = "转正前 X 天发起申请，正整数")
    @NotNull(message = "转正申请时间不能为空")
    @Min(value = 1, message = "转正申请时间必须大于0天")
    private Integer applyDays;

    @Schema(description = "实习生：入职后 N 个月通过考核期，仅实习生方案必填")
    @Min(value = 1, message = "通过考核期月数必须大于0")
    private Integer passMonths;

    @Schema(description = "领航员分配方式：AUTO 自动匹配 / MANUAL 人工分配")
    @NotNull(message = "领航员分配方式不能为空")
    private NavigatorModeEnum navigatorMode;

    @Schema(description = "领航员类型：自动匹配取 DIRECT_LEADER/SPECIFIED，人工分配取 DIRECT_LEADER/HRBP")
    @NotNull(message = "领航员类型不能为空")
    private NavigatorTypeEnum navigatorType;

    @Schema(description = "指定人员ID，自动匹配 + 指定人员时必填")
    @Size(max = 64, message = "指定人员ID不能超过64个字符")
    private String navigatorId;

    @Schema(description = "指定人员名称")
    @Size(max = 64, message = "指定人员名称不能超过64个字符")
    private String navigatorName;

    @Schema(description = "是否启用试用期评估事项")
    private Integer assessEnabled;

    @Schema(description = "评估模板版本行id，启用评估时必填")
    private Long templateId;

    @Schema(description = "AI 评价开关，默认关闭")
    private Integer aiEvalEnabled;

    @Schema(description = "适用人群条件")
    @Valid
    private List<SchemeScopeDTO> scopes;

    @Schema(description = "节点时间，启用评估时两个环节都必填")
    @Valid
    private List<SchemeNodeTimeDTO> nodeTimes;

    @Schema(description = "转正标准，最多 10 条")
    @Valid
    private List<SchemeStandardDTO> standards;

    @Schema(description = "流程传值映射")
    @Valid
    private List<SchemeValueMapDTO> valueMaps;
}
