package com.epm.probation.api.dto;

import com.epm.probation.api.enums.SatisfyModeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 转正标准入参
 *
 * <p>多条标准之间恒为「且」，所以标准本身没有「满足方式」以外的组合开关；
 * {@code satisfyMode} 只控制这一条标准内部的连接词。
 */
@Data
public class SchemeStandardDTO {

    @Schema(description = "标准序号，从 1 开始，最多 10 条")
    @NotNull(message = "标准序号不能为空")
    private Integer seqNo;

    @Schema(description = "同一标准内：ALL 全部（且） / ANY 任一（或）")
    @NotNull(message = "满足方式不能为空")
    private SatisfyModeEnum satisfyMode;

    @Schema(description = "条件列表")
    @NotEmpty(message = "每条标准至少需要一个条件")
    @Valid
    private List<SchemeStandardCondDTO> conds;
}
