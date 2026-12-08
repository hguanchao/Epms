package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 指标得分规则条件
 *
 * <p>{@code metricCode} 指向 {@code ep_metric_dict}，而不是指标名称——
 * 考核数据改名不影响已配置的规则。数值阈值与文本阈值二选一，
 * 由 {@code operator} 决定用哪一个。
 */
@Data
@TableName("ep_metric_score_cond")
@EqualsAndHashCode(callSuper = true)
public class MetricScoreCond extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 规则id
     */
    private Long ruleId;

    /**
     * 关联考核数据编码
     */
    private String metricCode;

    /**
     * 比较符 GT/LT/EQ/NE/GE/LE/TEXT_EQ/TEXT_NE
     */
    private String operator;

    /**
     * 数值阈值，数值类比较符必填
     */
    private BigDecimal thresholdNum;

    /**
     * 文本阈值，文本类比较符必填
     */
    private String thresholdText;

    /**
     * 条件序号
     */
    private Integer condSeq;
}
