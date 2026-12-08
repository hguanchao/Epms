package com.epm.probation.api.vo;

import com.epm.probation.api.enums.SatisfyModeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 指标得分规则
 *
 * <p>{@code standardText} 是服务端生成的评分标准文案，
 * 格式 `【10分】新员工成长路径 等于 按时完成 且 新员工带教鉴定 ≥80`【需求 4.1】。
 * 前端只负责展示，不自己拼字符串——拼法一旦分叉，两处文案就会不一致。
 */
@Data
public class MetricRuleVO {

    @Schema(description = "规则序号，1 优先级最高")
    private Integer ruleSeq;

    @Schema(description = "满足方式：ALL全部 ANY任一")
    private SatisfyModeEnum satisfyMode;

    @Schema(description = "满足方式名称")
    private String satisfyModeName;

    @Schema(description = "该规则得分")
    private Integer score;

    @Schema(description = "评分标准文案")
    private String standardText;

    @Schema(description = "条件列表")
    private List<MetricCondVO> conds;
}
