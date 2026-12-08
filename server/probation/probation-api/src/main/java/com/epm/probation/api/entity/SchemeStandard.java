package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 方案转正标准
 *
 * <p>多条标准之间「且」；同一标准内的条件按 {@code satisfyMode} 决定「且/或」。
 * 文案在保存时生成，员工侧不再重新拼装【需求 4.3.5】。
 */
@Data
@TableName("ep_scheme_standard")
@EqualsAndHashCode(callSuper = true)
public class SchemeStandard extends BaseEntity {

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
     * 标准序号，从 1 开始
     */
    private Integer seqNo;

    /**
     * 同一标准内 1全部（且） 2任一（或）
     */
    private Integer satisfyMode;

    /**
     * 自动生成的标准文案
     */
    private String standardText;
}
