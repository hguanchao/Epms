package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 批量调整结果
 *
 * <p>权限/入参校验失败时整单拒绝；业务状态不满足时逐条返回失败原因，其余照常处理。
 */
@Data
public class BatchAdjustResultVO {

    @Schema(description = "提交条数")
    private int total;

    @Schema(description = "成功条数")
    private int success;

    @Schema(description = "失败明细")
    private List<BatchAdjustFailureVO> failures;
}
