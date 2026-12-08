package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * 试用期员工主档
 *
 * <p>字段全部映射：更新走「实体 + where」，只靠非空字段拼 SET，漏映射会导致该字段
 * 悄悄不参与更新。状态编码见 {@link com.epm.probation.api.enums.ProbationStatusEnum} 等。
 *
 * <p>{@code version} 用于乐观锁：推送可能并发，同一 data_id 靠它挡住后到的旧报文覆盖。
 */
@Data
@TableName("ep_employee")
@EqualsAndHashCode(callSuper = true)
public class Employee extends BaseEntity {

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
     * 员工ID
     */
    private String empId;

    /**
     * 员工姓名
     */
    private String empName;

    /**
     * 试用期开始任职记录ID，固定不变
     */
    private String startAssignId;

    /**
     * 试用期结束任职记录ID
     */
    private String endAssignId;

    /**
     * 最近一次更新关联任职记录ID
     */
    private String linkAssignId;

    /**
     * 试用期开始日期，固定不变
     */
    private LocalDate startDate;

    /**
     * 任职记录的试用期结束日期
     *
     * <p>只用于推算预计转正时间；{@link #endDate} 是终止日期（转正/离职时写入），
     * 两者语义不同，不能互相替代。
     */
    private LocalDate probationEndDate;

    /**
     * 试用期结束日期
     */
    private LocalDate endDate;

    /**
     * 部门ID
     */
    private String deptId;

    /**
     * 部门名称
     */
    private String deptName;

    /**
     * 部门物化路径 /1/12/1203/
     */
    private String deptPath;

    /**
     * 部门类别
     */
    private String deptCategory;

    /**
     * 岗位ID
     */
    private String positionId;

    /**
     * 岗位名称
     */
    private String positionName;

    /**
     * 职等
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
     * 变动事件
     */
    private String changeEvent;

    /**
     * 管培生类型
     */
    private String traineeType;

    /**
     * 行政人员类别
     */
    private String adminStaffType;

    /**
     * 直属上级ID
     */
    private String leaderId;

    /**
     * 直属上级名称
     */
    private String leaderName;

    /**
     * HRBP ID
     */
    private String hrbpId;

    /**
     * HRBP 名称
     */
    private String hrbpName;

    /**
     * 员工邮箱，祝贺信/预警邮件收件地址（任职推送携带）
     */
    private String email;

    /**
     * 方案版本行id（ep_scheme.id）
     */
    private Long schemeId;

    /**
     * 方案类型 1试用期转正 2实习生通过考核期
     */
    private Integer schemeType;

    /**
     * 匹配方式 1自动 2指定 3重新匹配
     */
    private Integer matchType;

    /**
     * 匹配状态 0待匹配 1成功 2异常
     */
    private Integer matchStatus;

    /**
     * 匹配时间
     */
    private Date matchTime;

    /**
     * 领航员ID
     */
    private String navigatorId;

    /**
     * 领航员名称
     */
    private String navigatorName;

    /**
     * 预计转正日期
     */
    private LocalDate expectedRegularDate;

    /**
     * 转正申请时间（留存）
     */
    private LocalDate applyDate;

    /**
     * 自动校验日（留存）
     */
    private LocalDate verifyDate;

    /**
     * 是否需要试用期评估 0否 1是
     */
    private Integer assessRequired;

    /**
     * AI 评价是否开启 0否 1是
     */
    private Integer aiEvalEnabled;

    /**
     * 试用期状态 1试用中 2已通过 3未通过
     */
    private Integer probationStatus;

    /**
     * 评估状态 1方案匹配异常 2不涉及 3评估中 4已完成
     */
    private Integer assessmentStatus;

    /**
     * 校验状态 1待验证 2正常 3异常
     */
    private Integer verifyStatus;

    /**
     * 两次校验明细与缺失项
     */
    private String verifyDetail;

    /**
     * 流程状态 1待发起 2发起失败 3待提交 4审批中 5待生效 6已生效 7生效失败 8已删除
     */
    private Integer flowStatus;

    /**
     * 基座单据ID
     */
    private String billId;

    /**
     * 基座单据编码
     */
    private String billCode;

    /**
     * 发起时间
     */
    private Date launchTime;

    /**
     * 最近回传时间
     */
    private Date callbackTime;

    /**
     * AI 总结状态 1未总结 2总结中 3已总结 4总结失败 5不涉及
     */
    private Integer aiSummaryStatus;

    /**
     * AI 失败原因 1传输异常 2超时 3不可用 4内容非法
     */
    private Integer aiFailReason;

    /**
     * AI 评估结果 1通过 2不通过 3不涉及 4未评估
     */
    private Integer aiResult;

    /**
     * 最终得分
     */
    private BigDecimal finalScore;

    /**
     * 出分时间
     */
    private Date scoreTime;

    /**
     * 乐观锁版本
     */
    private Integer version;
}
