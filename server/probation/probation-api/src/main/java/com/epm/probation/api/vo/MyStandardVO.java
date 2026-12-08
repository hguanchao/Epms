package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 员工端「转正标准」行
 */
@Data
public class MyStandardVO {

    private Integer seqNo;

    @Schema(description = "标准文案")
    private String standardText;

    @Schema(description = "达成状态名：已达成/未达成/待判定")
    private String achieveStatusName;

    @Schema(description = "是否已达成，待判定为 false")
    private Boolean achieved;
}
