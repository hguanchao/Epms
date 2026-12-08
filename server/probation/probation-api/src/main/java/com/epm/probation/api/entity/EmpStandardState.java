package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 员工转正标准达成状态
 *
 * <p>每条标准一行，匹配时初始化为「待判定」，后续由标准判定任务回填。
 */
@Data
@TableName("ep_emp_standard_state")
@EqualsAndHashCode(callSuper = true)
public class EmpStandardState extends BaseEntity {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 数据ID
     */
    private String dataId;

    /**
     * 方案标准版本行id
     */
    private Long standardId;

    /**
     * 达成状态 1待判定 2已达成 3未达成
     */
    private Integer achieveStatus;
}
