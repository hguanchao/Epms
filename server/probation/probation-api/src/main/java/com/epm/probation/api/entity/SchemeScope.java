package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 方案适用人群条件
 *
 * <p>一条记录代表一个条件维度，取值以 JSON 数组存放（部门/岗位存 id，
 * 类别/职等存码值）。不同记录之间「且」、同一记录内「或」【需求 4.3.2】。
 */
@Data
@TableName("ep_scheme_scope")
@EqualsAndHashCode(callSuper = true)
public class SchemeScope extends BaseEntity {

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
     * 条件类型 1部门 2剔除部门 3部门类别 4岗位 5职等 6行政人员类别 7管培生类型
     */
    private Integer scopeType;

    /**
     * 取值数组的 JSON 文本，如 {@code ["12","1203"]}
     */
    private String scopeValues;
}
