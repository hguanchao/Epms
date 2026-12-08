package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 员工汇算结果
 *
 * <p>唯一键 {@code data_id}：汇算是幂等覆盖写，同一员工只保留一行，
 * {@code calc_source} 记录最近一次分数的来源。
 */
@Data
@TableName("ep_emp_assessment")
@EqualsAndHashCode(callSuper = true)
public class EmpAssessment extends BaseEntity {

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
     * 评估项总分，已按权重折算
     */
    private BigDecimal evalScore;

    /**
     * 加分项总分
     */
    private BigDecimal bonusScore;

    /**
     * 减分项总分（正数，最终得分里相减）
     */
    private BigDecimal deductScore;

    /**
     * 最终得分
     */
    private BigDecimal finalScore;

    /**
     * 计算时间
     */
    private Date calcTime;

    /**
     * 来源 1环节完成 2定时补算 3发起前重算
     */
    private Integer calcSource;
}
