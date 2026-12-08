package com.epm.probation.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 批量催办请求
 */
@Data
public class UrgeDTO {

    @Schema(description = "员工数据ID列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> dataIds;
}
