package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 催办结果
 */
@Data
public class UrgeResultVO {

    @Schema(description = "覆盖的待办环节数")
    private int nodeCount;

    @Schema(description = "接收人数")
    private int receiverCount;

    @Schema(description = "发送成功人数")
    private int successCount;

    @Schema(description = "发送失败人数")
    private int failCount;
}
