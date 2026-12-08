package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.util.Date;

/**
 * 员工副本
 *
 * <p>只读，不允许人工新增/编辑。推送报文里的直属上级直接取本报文的 {@code directLeaderId}，
 * 本报文只作为「基座未带上级时」的兜底来源；{@code hrbp} 同理，优先走组织树上溯。
 */
@Data
@TableName("ep_staff")
@EqualsAndHashCode(callSuper = true)
public class Staff extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 基座员工ID
     */
    private String empId;

    /**
     * 员工姓名
     */
    private String empName;

    /**
     * 部门ID
     */
    private String deptId;

    /**
     * 部门名称
     */
    private String deptName;

    /**
     * 岗位ID
     */
    private String positionId;

    /**
     * 岗位名称
     */
    private String positionName;

    /**
     * 职等 L1~L14
     */
    private String jobLevel;

    /**
     * 用工类型
     */
    private String employmentType;

    /**
     * 岗位状态
     */
    private String postStatus;

    /**
     * 行政人员类别
     */
    private String adminStaffType;

    /**
     * 管培生类型
     */
    private String traineeType;

    /**
     * 直属上级ID
     */
    private String leaderId;

    /**
     * 直属上级名称
     */
    private String leaderName;

    /**
     * HRBP ID，部门无 HRBP 时逐级向上取
     */
    private String hrbpId;

    /**
     * HRBP 名称
     */
    private String hrbpName;

    /**
     * 邮箱，催办通知收件地址（基座员工同步携带）
     */
    private String email;

    /**
     * 入职日期
     */
    private LocalDate entryDate;

    /**
     * 状态 1在职 0离职
     */
    private Integer status;

    /**
     * 最近同步时间
     */
    private Date syncTime;
}
