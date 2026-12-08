package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 流程记录（时间轴）
 *
 * <p>仅记录人工动作与终止；自动确认不落此表，避免时间轴被系统动作淹没【设计 4.3.4】。
 */
@Data
@TableName("ep_node_record")
@EqualsAndHashCode(callSuper = true)
public class NodeRecord extends BaseEntity {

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
     * 环节类型 1目标确认 2结果确认
     */
    private Integer nodeType;

    /**
     * 动作 1人工确认 2自动确认 3终止
     */
    private Integer actionType;

    /**
     * 操作人ID，自动动作可为空
     */
    private String operatorId;

    /**
     * 操作人名称
     */
    private String operatorName;

    /**
     * 操作时间
     */
    private Date operateTime;

    /**
     * 备注
     */
    private String remark;
}
