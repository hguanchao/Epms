package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

/**
 * 延期转正结果
 */
@Data
public class PostponeResultVO {

    @Schema(description = "新的预计转正时间")
    private LocalDate expectedRegularDate;

    @Schema(description = "联动后的转正申请时间")
    private LocalDate applyDate;

    @Schema(description = "联动后的考核数据校验日")
    private LocalDate verifyDate;

    @Schema(description = "结果确认环节是否退回待开始")
    private Boolean resultConfirmReset;
}
