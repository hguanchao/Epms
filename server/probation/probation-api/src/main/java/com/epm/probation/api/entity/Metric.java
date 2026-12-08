package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 试用期指标（版本化）
 *
 * <p>每个版本一行：{@code configKey} 跨版本不变，{@code id} 每版不同。
 * 历史版本 {@code isCurrent} 置 null，靠唯一键 {@code (config_key, is_current)}
 * 保证同一指标最多一个当前版。员工侧 {@code ep_emp_config_ref} 钉的是 {@code id}。
 */
@Data
@TableName("ep_metric")
@EqualsAndHashCode(callSuper = true)
public class Metric extends BaseEntity {

    /**
     * 数据id，每个版本一行
     */
    @TableId
    private Long id;

    /**
     * 指标稳定标识，跨版本不变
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
     * 分类ID
     */
    private Long categoryId;

    /**
     * 指标类型 1评估项 2加分项 3减分项
     */
    private Integer metricType;

    /**
     * 指标名称，仅当前版要求全局唯一
     */
    private String metricName;

    /**
     * 指标说明，≤1000 字
     */
    private String metricDesc;

    /**
     * 评估方式，本期锁定 QUANT
     */
    private String evalMode;

    /**
     * 计分方式，本期锁定 AUTO
     */
    private String scoreMode;

    /**
     * 计分上限=规则最大分值，最大 999
     */
    private Integer scoreCap;

    /**
     * 低分改进建议，AI Prompt 来源
     */
    private String improvementSuggestion;

    /**
     * 状态 1启用 0停用，仅当前版有意义
     */
    private Integer status;

    /**
     * 被当前版模板引用次数
     */
    private Integer refCount;
}
