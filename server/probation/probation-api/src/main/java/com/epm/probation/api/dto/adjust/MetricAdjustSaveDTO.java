package com.epm.probation.api.dto.adjust;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 数据调整保存请求
 *
 * <p>整单语义：任何一项不合法或不可编辑都整单拒绝，不做部分成功【设计 5.3.6】。
 */
@Data
public class MetricAdjustSaveDTO {

    @Schema(description = "调整原因，写入审计日志", requiredMode = Schema.RequiredMode.REQUIRED)
    private String reason;

    @Schema(description = "待调整的数据项", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<MetricAdjustItemDTO> items;
}
