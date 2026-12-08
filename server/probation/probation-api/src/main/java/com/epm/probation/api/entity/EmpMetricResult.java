package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 员工指标得分位
 *
 * <p>每指标一行，匹配时按模板顺序固化；出分后回填 {@code hitScore} 与 {@code hitRuleSeq}。
 * 指标名称、权重、计分上限不在这里存，读 {@code ep_metric} 的版本行。
 */
@Data
@TableName("ep_emp_metric_result")
@EqualsAndHashCode(callSuper = true)
public class EmpMetricResult extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 数据ID
     */
    private String dataId;

    /**
     * 指标版本行id
     */
    private Long metricId;

    /**
     * 展示排序，按模板顺序固化
     */
    private Integer sortNo;

    /**
     * 命中规则得分
     */
    private BigDecimal hitScore;

    /**
     * 命中的规则序号
     */
    private Integer hitRuleSeq;
}
