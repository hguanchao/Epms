package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 方案标准条件
 */
@Data
@TableName("ep_scheme_standard_cond")
@EqualsAndHashCode(callSuper = true)
public class SchemeStandardCond extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 标准id
     */
    private Long standardId;

    /**
     * 关联考核数据编码
     */
    private String metricCode;

    /**
     * 比较符 GT/GE/LT/LE/EQ/NE/TEXT_EQ/TEXT_NE
     */
    private String operator;

    /**
     * 数值阈值
     */
    private BigDecimal thresholdNum;

    /**
     * 文本阈值
     */
    private String thresholdText;

    /**
     * 条件序号
     */
    private Integer condSeq;
}
