package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 指标分类
 *
 * <p>仅用于指标归类与筛选项，不参与计分。同级名称唯一由
 * {@code uk_parent_name} 保证；删除前必须确认没有指标挂在该分类下。
 */
@Data
@TableName("ep_metric_category")
@EqualsAndHashCode(callSuper = true)
public class MetricCategory extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 父分类ID，根为 0
     */
    private Long parentId;

    /**
     * 分类名称，≤20 字
     */
    private String categoryName;

    /**
     * 层级，根=1
     */
    private Integer level;

    /**
     * 同级排序
     */
    private Integer sortNo;

    /**
     * 状态 1启用 0停用
     */
    private Integer status;
}
