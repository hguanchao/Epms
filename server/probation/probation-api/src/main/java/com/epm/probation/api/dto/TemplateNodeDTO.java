package com.epm.probation.api.dto;

import com.epm.probation.api.enums.ExecutorTypeEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.enums.NotifyTargetEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 模板环节入参
 *
 * <p>通知对象在入参里是枚举列表而不是逗号串：让前端拼字符串会把校验责任
 * 推给后端解析，非法码值只能靠字符串比对发现。
 */
@Data
public class TemplateNodeDTO {

    @Schema(description = "环节类型：TARGET_CONFIRM 目标确认 / RESULT_CONFIRM 结果确认")
    @NotNull(message = "环节类型不能为空")
    private NodeTypeEnum nodeType;

    @Schema(description = "执行人类型：EMPLOYEE / NAVIGATOR / DIRECT_LEADER / HRBP / SPECIFIED")
    @NotNull(message = "执行人不能为空")
    private ExecutorTypeEnum executorType;

    @Schema(description = "指定人员ID，执行人类型为 SPECIFIED 时必填")
    @Size(max = 64, message = "指定人员ID不能超过64个字符")
    private String executorId;

    @Schema(description = "指定人员名称")
    @Size(max = 64, message = "指定人员名称不能超过64个字符")
    private String executorName;

    @Schema(description = "完成通知对象，可多选")
    private List<NotifyTargetEnum> notifyTargets;

    @Schema(description = "环节顺序，不传按环节类型排序")
    private Integer sortNo;
}
