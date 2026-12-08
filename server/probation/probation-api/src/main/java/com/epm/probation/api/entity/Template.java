package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 评估模板
 *
 * <p>版本化配置：{@code config_key} 跨版本不变，{@code is_current=1} 指向当前版。
 * 方案引用的是具体版本行 id，因此改模板不会影响已匹配的员工【需求 5.1】。
 */
@Data
@TableName("ep_template")
@EqualsAndHashCode(callSuper = true)
public class Template extends BaseEntity {

    /**
     * 数据id，每个版本一行
     */
    @TableId
    private Long id;

    /**
     * 模板稳定标识，新建时与 {@code templateCode} 相同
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
     * 模板编码，系统自动生成，界面展示用
     */
    private String templateCode;

    /**
     * 模板分类id
     */
    private Long categoryId;

    /**
     * 模板名称，≤50 字
     */
    private String templateName;

    /**
     * 项目说明，≤1000 字
     */
    private String description;

    /**
     * 状态 1启用 0停用
     */
    private Integer status;

    /**
     * 被当前版方案引用次数
     */
    private Integer refCount;
}
