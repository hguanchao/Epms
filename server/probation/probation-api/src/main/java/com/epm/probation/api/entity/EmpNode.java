package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.util.Date;

/**
 * 员工环节
 *
 * <p>生成时一次性落 {@code startDate} / {@code endDate}，运行期只读、不重新推算【约束 C2】。
 * 状态编码见 {@link com.epm.probation.api.enums.NodeStatusEnum}，
 * 完成方式见 {@link com.epm.probation.api.enums.CompleteModeEnum}。
 */
@Data
@TableName("ep_emp_node")
@EqualsAndHashCode(callSuper = true)
public class EmpNode extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 数据ID：开始任职记录ID_员工ID
     */
    private String dataId;

    /**
     * 事项ID
     */
    private Long itemId;

    /**
     * 环节类型 1目标确认 2结果确认
     */
    private Integer nodeType;

    /**
     * 环节顺序
     */
    private Integer seqNo;

    /**
     * 执行人类型 1被评估人 2领航员 3直属上级 4HRBP 5指定人员
     */
    private Integer executorType;

    /**
     * 执行人ID
     */
    private String executorId;

    /**
     * 执行人名称
     */
    private String executorName;

    /**
     * 开始日期，生成即固化
     */
    private LocalDate startDate;

    /**
     * 截止日期，生成即固化
     */
    private LocalDate endDate;

    /**
     * 状态 1待开始 2进行中 3已超期 4已完成 5已终止
     */
    private Integer status;

    /**
     * 完成时间
     */
    private Date completeTime;

    /**
     * 完成方式 1人工 2自动
     */
    private Integer completeMode;
}
