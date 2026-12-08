package com.epm.probation.biz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * XXL-Job 配置
 *
 * <p>xxl-job-core 2.4.x 不自带 Spring Boot 自动配置，官方做法是自己声明
 * {@code XxlJobSpringExecutor}，本类承接 {@code xxl.job.*} 的绑定。
 *
 * <p>字段名与 Nacos 中的写法不必逐字一致：Spring Boot 的宽松绑定会把
 * {@code logretentiondays} 与 {@code logRetentionDays} 视为同一属性。
 */
@Data
@ConfigurationProperties(prefix = "xxl.job")
public class XxlJobProperties {

    /**
     * 是否注册执行器。本地调接口时可设为 false，避免没有调度中心时反复重连
     */
    private boolean enabled = true;

    /**
     * 调度中心
     */
    private Admin admin = new Admin();

    /**
     * 通讯令牌，调度中心与执行器必须一致
     */
    private String accessToken;

    /**
     * 执行器
     */
    private Executor executor = new Executor();

    /**
     * 调度中心配置
     */
    @Data
    public static class Admin {

        /**
         * 调度中心地址，多个用逗号分隔
         */
        private String addresses;
    }

    /**
     * 执行器配置
     */
    @Data
    public static class Executor {

        /**
         * 执行器 AppName，需与调度中心登记的一致
         */
        private String appName;

        /**
         * 注册地址，留空则由执行器按网卡自动推断
         */
        private String address;

        /**
         * 注册 IP，留空则自动推断
         */
        private String ip;

        /**
         * 执行器端口
         */
        private int port = 9999;

        /**
         * 任务日志目录
         */
        private String logPath = "./logs/xxl-job";

        /**
         * 任务日志保留天数
         */
        private int logRetentionDays = 30;
    }
}
