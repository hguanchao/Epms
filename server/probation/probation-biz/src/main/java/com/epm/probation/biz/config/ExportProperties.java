package com.epm.probation.biz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 导出配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "epm.export")
public class ExportProperties {

    /**
     * 文件存放目录；默认系统临时目录
     */
    private String dir = System.getProperty("java.io.tmpdir") + "/epms-export";

    /**
     * 单用户并发任务上限
     */
    private int maxConcurrent = 2;

    /**
     * 文件保留天数
     */
    private int expireDays = 7;

    /**
     * 单次导出行数上限
     */
    private int maxRows = 50000;
}
