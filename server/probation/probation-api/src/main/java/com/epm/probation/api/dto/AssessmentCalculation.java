package com.epm.probation.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 汇算结果
 *
 * <p>三个分项分开返回而不是只给最终分：发起前校验要区分「评估项得分不足」与
 * 「减分项扣分过多」，只有一个总分无法定位问题。
 */
@Data
public class AssessmentCalculation {

    @Schema(description = "评估项总分，已按权重折算")
    private BigDecimal evalScore;

    @Schema(description = "加分项总分")
    private BigDecimal bonusScore;

    @Schema(description = "减分项总分（正数）")
    private BigDecimal deductScore;

    @Schema(description = "最终得分＝评估项 + 加分 − 减分")
    private BigDecimal finalScore;

    @Schema(description = "逐指标命中结果")
    private List<MetricHit> hits;

    /**
     * 单个指标的命中结果
     *
     * @param metricId   指标版本行id
     * @param sortNo     展示排序
     * @param hitScore   命中得分，未命中为 0
     * @param hitRuleSeq 命中的规则序号，未命中为 null
     */
    public record MetricHit(Long metricId, Integer sortNo, Integer hitScore, Integer hitRuleSeq) {
    }
}
