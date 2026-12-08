package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 指标得分规则
 *
 * <p>{@code metricId} 指向的是指标**版本行 id**，因此规则天然属于该版本，
 * 不需要自己再背版本号。每个版本最多 10 条规则，{@code ruleSeq} 从 1 开始，
 * 序号小的优先命中。
 */
@Data
@TableName("ep_metric_score_rule")
@EqualsAndHashCode(callSuper = true)
public class MetricScoreRule extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 指标版本行id
     */
    private Long metricId;

    /**
     * 规则序号，1 优先级最高
     */
    private Integer ruleSeq;

    /**
     * 满足方式 1全部 2任一
     */
    private Integer satisfyMode;

    /**
     * 该规则得分，0~999
     */
    private Integer score;
}
