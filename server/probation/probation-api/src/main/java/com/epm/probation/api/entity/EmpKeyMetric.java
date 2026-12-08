package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 关键考核数据集合
 *
 * <p>指标计分规则、转正标准、流程传值三类引用去重后的结果，带来源位标记。
 * 考核数据更新任务按这个集合决定「该给谁取哪些数」，不用每次反查配置。
 */
@Data
@TableName("ep_emp_key_metric")
@EqualsAndHashCode(callSuper = true)
public class EmpKeyMetric extends BaseEntity {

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
     * 考核数据编码
     */
    private String metricCode;

    /**
     * 来源集合 1指标计算 2转正标准 4流程传值，如 1,2
     */
    private String sourceTypes;

    /**
     * 排序，按来源组：标准 &lt; 指标 &lt; 传值
     */
    private Integer sortNo;
}
