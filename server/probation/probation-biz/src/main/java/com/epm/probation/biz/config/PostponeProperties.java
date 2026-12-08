package com.epm.probation.biz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 延期转正配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "epm.postpone")
public class PostponeProperties {

    /**
     * 是否执行重置清单（得分/校验/AI/标准状态）。
     *
     * <p>需求 L-18 的最终清单待业务确认，关闭后只更新日期与环节起止，便于灰度对比。
     */
    private boolean resetEnabled = true;

    /**
     * 员工级锁有效期（秒）
     */
    private int lockSeconds = 30;
}
