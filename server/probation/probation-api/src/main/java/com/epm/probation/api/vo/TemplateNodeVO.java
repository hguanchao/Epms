package com.epm.probation.api.vo;

import com.epm.probation.api.enums.ExecutorTypeEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.enums.NotifyTargetEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 模板环节
 */
@Data
public class TemplateNodeVO {

    @Schema(description = "环节类型：TARGET_CONFIRM / RESULT_CONFIRM")
    private NodeTypeEnum nodeType;

    @Schema(description = "环节类型名称")
    private String nodeTypeName;

    @Schema(description = "执行人类型")
    private ExecutorTypeEnum executorType;

    @Schema(description = "执行人类型名称")
    private String executorTypeName;

    @Schema(description = "指定人员ID")
    private String executorId;

    @Schema(description = "指定人员名称")
    private String executorName;

    @Schema(description = "完成通知对象")
    private List<NotifyTargetEnum> notifyTargets;

    @Schema(description = "完成通知对象名称，与 notifyTargets 顺序一致")
    private List<String> notifyTargetNames;

    @Schema(description = "环节顺序")
    private Integer sortNo;
}
