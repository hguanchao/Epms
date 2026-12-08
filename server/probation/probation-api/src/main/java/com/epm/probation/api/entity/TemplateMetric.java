package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 模板指标
 *
 * <p>{@code metricId} 指向指标的**版本行**，不是稳定标识：模板引用的指标版本
 * 在模板发布时就固定下来，指标后续发布新版本不会自动穿透到已有模板【需求 5.1】。
 * 需要升级指标版本必须在模板里显式重选，否则无法解释「只改了模板名称，
 * 评分规则却变了」。
 */
@Data
@TableName("ep_template_metric")
@EqualsAndHashCode(callSuper = true)
public class TemplateMetric extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 模板版本行id
     */
    private Long templateId;

    /**
     * 指标版本行id
     */
    private Long metricId;

    /**
     * 权重%，仅评估项有值；常规区权重和须等于 100
     */
    private BigDecimal weight;

    /**
     * 排序，常规区与加减分区各自独立编号
     */
    private Integer sortNo;
}
