package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 考核数据口径字典
 *
 * <p>本表是「考核数据」的唯一命名来源：规则、转正标准、流程传值都只引用
 * {@code metricCode}，展示时再回查名称。40 项口径的编码与取数说明以
 * 《考核数据口径》文档为准，代码侧不硬编码任何一项（QD-22）。
 */
@Data
@TableName("ep_metric_dict")
@EqualsAndHashCode(callSuper = true)
public class MetricDict extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 考核数据编码，规则/标准/传值均引用此值
     */
    private String metricCode;

    /**
     * 考核数据名称，Prompt 中原样引用
     */
    private String metricName;

    /**
     * 页面展示文案
     */
    private String displayName;

    /**
     * 分类：培训/业绩/参才认证/参测测评/人才评估/参课培训
     */
    private String category;

    /**
     * 数据类型 1数值 2文本
     */
    private Integer dataType;

    /**
     * 单位，如 %、分、次
     */
    private String unit;

    /**
     * 获取方式，如 定时取数/接口同步/人工
     */
    private String fetchMode;

    /**
     * 数据口径说明
     */
    private String caliber;

    /**
     * 更新时机，如 每日/每月1号
     */
    private String updateTiming;

    /**
     * 来源系统：基座/参才/参测/数仓
     */
    private String sourceSystem;

    /**
     * 展示排序
     */
    private Integer sortNo;

    /**
     * 状态 1启用 0停用
     */
    private Integer status;
}
