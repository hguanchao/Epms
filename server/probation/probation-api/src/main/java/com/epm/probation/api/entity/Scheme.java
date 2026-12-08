package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 试用期方案
 *
 * <p>版本化配置：所有子表（适用人群、节点时间、转正标准、流程传值）都挂在版本行 id 下，
 * 发布新版本时整组复制。员工匹配时钉住的是版本行 id，改方案不影响已匹配员工【需求 5.1】。
 */
@Data
@TableName("ep_scheme")
@EqualsAndHashCode(callSuper = true)
public class Scheme extends BaseEntity {

    /**
     * 数据id，每个版本一行
     */
    @TableId
    private Long id;

    /**
     * 方案稳定标识，新建时与 {@code schemeCode} 相同
     */
    private String configKey;

    /**
     * 版本号，从 1 递增
     */
    private Integer version;

    /**
     * 当前版=1，历史版=null
     */
    private Integer isCurrent;

    /**
     * 方案编码，系统自动生成
     */
    private String schemeCode;

    /**
     * 方案名称，≤50 字
     */
    private String schemeName;

    /**
     * 说明，≤200 字
     */
    private String description;

    /**
     * 方案类型 1试用期转正 2实习生通过考核期
     */
    private Integer schemeType;

    /**
     * 优先级，数值越大越先匹配
     */
    private Integer priority;

    /**
     * 状态 1启用 0停用
     */
    private Integer status;

    /**
     * 转正前 X 天发起申请
     */
    private Integer applyDays;

    /**
     * 实习生：入职后 N 个月通过考核期，仅类型 2 有值
     */
    private Integer passMonths;

    /**
     * 领航员分配方式 1自动匹配 2人工分配
     */
    private Integer navigatorMode;

    /**
     * 领航员类型：自动匹配取 1/2，人工分配取 1/3
     */
    private Integer navigatorType;

    /**
     * 指定领航员ID，仅自动匹配 + 指定人员时必填
     */
    private String navigatorId;

    /**
     * 指定领航员名称，与 id 同时写入，避免列表页再查一次人员中心
     */
    private String navigatorName;

    /**
     * 是否启用试用期评估事项
     */
    private Integer assessEnabled;

    /**
     * 评估模板版本行id，启用评估时必填
     */
    private Long templateId;

    /**
     * AI 评价开关，默认关闭
     */
    private Integer aiEvalEnabled;

    /**
     * 被员工引用数，仅当前版统计
     */
    private Integer refCount;
}
