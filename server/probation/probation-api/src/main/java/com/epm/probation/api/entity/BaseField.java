package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 基座转正表单字段字典
 *
 * <p>流程传值的下拉来源。基座字段由基座维护，本系统只读：
 * 保存方案时校验字段存在，发起流程时按 {@code fieldKey} 传参。
 */
@Data
@TableName("ep_base_field")
@EqualsAndHashCode(callSuper = true)
public class BaseField extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 基座字段标识
     */
    private String fieldKey;

    /**
     * 字段名称
     */
    private String fieldName;

    /**
     * 数据类型 1数值 2文本 3日期
     */
    private Integer dataType;

    /**
     * 展示排序
     */
    private Integer sortNo;

    /**
     * 状态 1启用 0停用
     */
    private Integer status;

    /**
     * 最近同步时间
     *
     * <p>只由同步入口写入，用来判断字典是否还在更新；与审计字段的 update_time 区分开：
     * 后者包含人工改动，这里只反映基座推送。
     */
    private Date syncTime;
}
