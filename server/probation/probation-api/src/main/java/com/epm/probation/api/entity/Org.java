package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 组织树副本
 *
 * <p>只读，不允许人工新增/编辑。{@code deptPath} 是物化路径（形如 {@code /1/12/1203/}），
 * 方案适用人群的前缀匹配与 HRBP 逐级上溯都靠它，必须是同步时一次算准的，
 * 不能在查询时临时拼。
 */
@Data
@TableName("ep_org")
@EqualsAndHashCode(callSuper = true)
public class Org extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 基座部门ID
     */
    private String deptId;

    /**
     * 部门名称
     */
    private String deptName;

    /**
     * 上级部门ID，根为 0
     */
    private String parentDeptId;

    /**
     * 物化路径，形如 /1/12/1203/
     */
    private String deptPath;

    /**
     * 层级，根=1
     */
    private Integer deptLevel;

    /**
     * 部门类别
     */
    private String deptCategory;

    /**
     * 部门负责人ID
     */
    private String leaderId;

    /**
     * 部门负责人名称
     */
    private String leaderName;

    /**
     * 部门HRBP ID，为空时沿 deptPath 向上查找
     */
    private String hrbpId;

    /**
     * 部门HRBP名称
     */
    private String hrbpName;

    /**
     * 同级排序
     */
    private Integer sortNo;

    /**
     * 状态 1正常 0停用
     */
    private Integer status;

    /**
     * 最近同步时间
     */
    private Date syncTime;
}
