package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 方案节点时间偏移
 *
 * <p>目标确认以入职日期为基准正推，结果确认以预计转正日期为基准倒推，
 * 因此两者的偏移大小关系相反【需求 4.3.4】。
 */
@Data
@TableName("ep_scheme_node_time")
@EqualsAndHashCode(callSuper = true)
public class SchemeNodeTime extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 方案版本行id
     */
    private Long schemeId;

    /**
     * 环节类型 1目标确认 2结果确认
     */
    private Integer nodeType;

    /**
     * 基准 1入职日期 2预计转正日期
     */
    private Integer offsetBase;

    /**
     * 开始偏移天数，0 及正整数
     */
    private Integer startOffset;

    /**
     * 截止偏移天数，0 及正整数
     */
    private Integer endOffset;

    /**
     * 截止前是否每日催办
     */
    private Integer remindEnabled;
}
