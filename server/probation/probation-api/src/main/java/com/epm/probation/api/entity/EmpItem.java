package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 员工事项
 *
 * <p>本期只有「试用期评估」一种事项可启用，另两类保留枚举但不生成。
 * {@code finalAccounted} 是终评内部记账位，不作为可见环节出现在时间轴上。
 */
@Data
@TableName("ep_emp_item")
@EqualsAndHashCode(callSuper = true)
public class EmpItem extends BaseEntity {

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
     * 事项类型 1带教计划制定 2试用期评估 3门店学习
     */
    private Integer itemType;

    /**
     * 模板版本行id，仅试用期评估有值
     */
    private Long templateId;

    /**
     * 事项状态 1未开始 2进行中 3已完成 4已终止
     */
    private Integer itemStatus;

    /**
     * 事项最终得分，非空即视为已出分
     */
    private BigDecimal finalScore;

    /**
     * 出分时间
     */
    private Date scoreTime;

    /**
     * 终评内部记账完成 1是
     */
    private Integer finalAccounted;

    /**
     * 完成时间
     */
    private Date completeTime;
}
