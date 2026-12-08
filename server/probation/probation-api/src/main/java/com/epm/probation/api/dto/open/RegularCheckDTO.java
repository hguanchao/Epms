package com.epm.probation.api.dto.open;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 转正校验请求（基座三入口调用）【设计 5.3.3】
 */
@Data
public class RegularCheckDTO {

    @Schema(description = "基座员工ID")
    @NotBlank(message = "员工ID不能为空")
    private String empId;

    @Schema(description = "试用期管理数据ID，可为空")
    private String probationDataId;
}
