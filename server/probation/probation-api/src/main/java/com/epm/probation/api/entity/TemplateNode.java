package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 模板环节
 *
 * <p>本期只允许目标确认、结果确认两类，每类最多一条【需求 4.2】。
 * {@code templateId} 指向模板的版本行，环节随版本复制。
 */
@Data
@TableName("ep_template_node")
@EqualsAndHashCode(callSuper = true)
public class TemplateNode extends BaseEntity {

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
     * 环节类型 1目标确认 2结果确认
     */
    private Integer nodeType;

    /**
     * 执行人类型 1被评估人 2领航员 3直属上级 4HRBP 5指定人员
     */
    private Integer executorType;

    /**
     * 指定人员ID，executorType=5 时必填
     */
    private String executorId;

    /**
     * 指定人员名称
     */
    private String executorName;

    /**
     * 完成通知对象，逗号分隔的码值串
     */
    private String notifyTargets;

    /**
     * 环节顺序
     */
    private Integer sortNo;
}
