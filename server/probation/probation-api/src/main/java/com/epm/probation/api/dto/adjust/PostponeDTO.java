package com.epm.probation.api.dto.adjust;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

/**
 * 延期转正请求
 */
@Data
public class PostponeDTO {

    @Schema(description = "新的预计转正时间，不能早于今天", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate newRegularDate;
}
