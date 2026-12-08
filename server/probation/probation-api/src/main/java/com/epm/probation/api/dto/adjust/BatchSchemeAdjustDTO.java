package com.epm.probation.api.dto.adjust;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 批量方案调整请求
 */
@Data
public class BatchSchemeAdjustDTO {

    @Schema(description = "员工数据ID列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> dataIds;

    @Schema(description = "指定方案时使用，方案版本行id")
    private Long schemeId;
}
