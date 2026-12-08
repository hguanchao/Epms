package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 方案流程传值映射
 *
 * <p>把考核数据的值映射到基座转正单据的字段上。同一方案内
 * 「一条考核数据只映射一个字段、一个字段只接一条数据」，
 * 由两个唯一键同时保证（{@code uk_scheme_metric} / {@code uk_scheme_field}）。
 */
@Data
@TableName("ep_scheme_value_map")
@EqualsAndHashCode(callSuper = true)
public class SchemeValueMap extends BaseEntity {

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
     * 考核数据编码
     */
    private String metricCode;

    /**
     * 基座字段标识
     */
    private String baseFieldKey;

    /**
     * 基座字段名称
     */
    private String baseFieldName;

    /**
     * 排序
     */
    private Integer sortNo;
}
