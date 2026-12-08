package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 模板分类
 *
 * <p>与指标分类是两棵树：指标分类描述「考核什么」（业绩、培训、红线），
 * 模板分类描述「适用谁」（门店、职能、实习生），混用会让 HR 无法给模板归类。
 * 同级名称唯一由 {@code uk_parent_name} 保证；删除前必须确认没有模板挂在该分类下。
 */
@Data
@TableName("ep_template_category")
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class TemplateCategory extends BaseEntity {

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
