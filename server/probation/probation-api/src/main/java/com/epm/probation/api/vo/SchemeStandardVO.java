package com.epm.probation.api.vo;

import com.epm.probation.api.enums.SatisfyModeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 转正标准
 */
@Data
public class SchemeStandardVO {

    @Schema(description = "标准版本行id，员工固化时写入 ep_emp_standard_state")
    private Long id;

    @Schema(description = "标准序号")
    private Integer seqNo;

    @Schema(description = "满足方式：ALL 全部（且） / ANY 任一（或）")
    private SatisfyModeEnum satisfyMode;

    @Schema(description = "满足方式名称")
    private String satisfyModeName;

    @Schema(description = "自动生成的标准文案，如「标准1：试用期评估得分 ≥ 80」")
    private String standardText;

    @Schema(description = "条件列表")
    private List<SchemeStandardCondVO> conds;
}
