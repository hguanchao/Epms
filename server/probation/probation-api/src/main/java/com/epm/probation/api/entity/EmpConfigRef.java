package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 员工配置版本引用
 *
 * <p>替代行级快照：员工侧只钉版本行 id，名称、权重、标准文案、传值字段一律读配置版本表。
 * 因此改配置不影响已匹配员工，同时不必为每个员工复制一份配置。
 */
@Data
@TableName("ep_emp_config_ref")
@EqualsAndHashCode(callSuper = true)
public class EmpConfigRef extends BaseEntity {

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
     * 配置类型 1方案 2模板 3指标
     */
    private Integer configType;

    /**
     * 配置稳定标识，排查与反查用
     */
    private String configKey;

    /**
     * 锁定的版本行id
     */
    private Long configId;

    /**
     * 版本号，仅用于展示与审计
     */
    private Integer configVersion;
}
