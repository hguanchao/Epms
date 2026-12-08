package com.epm.probation.api.dto.adjust;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 环节执行人改派
 *
 * <p>姓名由服务端从员工副本回查，不接受前端传入，避免把显示名写成任意字符串。
 */
@Data
public class NodeExecutorDTO {

    @Schema(description = "环节主键", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeId;

    @Schema(description = "新执行人的基座员工ID；空串表示清空", requiredMode = Schema.RequiredMode.REQUIRED)
    private String executorId;
}
