package com.epm.probation.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 模拟推送后立即刷新考核数据的请求（仅测试环境）
 */
@Data
public class MockMetricRefreshDTO {

    @Schema(description = "员工ID列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> empIds;
}
