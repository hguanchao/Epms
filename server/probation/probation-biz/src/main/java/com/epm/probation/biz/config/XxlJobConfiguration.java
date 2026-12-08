package com.epm.probation.biz.config;

import com.epm.common.core.utils.StrUtil;
import com.xxl.job.core.executor.impl.XxlJobSpringExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * XXL-Job 执行器装配
 *
 * <p>执行器内嵌在 {@code epms-probation} 进程内，不单独部署任务节点：
 * 任务要读业务表、复用事务与数据源，独立节点只会多一层无谓的远程调用。
 *
 * <p>{@code xxl.job.enabled=false} 时不注册执行器，用于只调管理端接口的本地联调，
 * 否则没有调度中心时会持续打印注册失败日志。
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(XxlJobProperties.class)
@ConditionalOnProperty(prefix = "xxl.job", name = "enabled", havingValue = "true", matchIfMissing = true)
public class XxlJobConfiguration {

    /**
     * 装配执行器
     *
     * @param properties XXL-Job 配置
     * @return 执行器
     */
    @Bean
    public XxlJobSpringExecutor xxlJobExecutor(XxlJobProperties properties) {
        XxlJobProperties.Executor executorConfig = properties.getExecutor();
        XxlJobSpringExecutor executor = new XxlJobSpringExecutor();
        executor.setAdminAddresses(properties.getAdmin().getAddresses());
        executor.setAppname(executorConfig.getAppName());
        executor.setPort(executorConfig.getPort());
        executor.setAccessToken(properties.getAccessToken());
        executor.setLogPath(executorConfig.getLogPath());
        executor.setLogRetentionDays(executorConfig.getLogRetentionDays());
        // 地址与 IP 留空时由执行器按网卡推断；容器内多网卡场景才需要显式指定
        if (StrUtil.isNotBlank(executorConfig.getAddress())) {
            executor.setAddress(executorConfig.getAddress());
        }
        if (StrUtil.isNotBlank(executorConfig.getIp())) {
            executor.setIp(executorConfig.getIp());
        }
        log.info("XXL-Job 执行器初始化 appname={} port={} admin={}",
                executorConfig.getAppName(), executorConfig.getPort(), properties.getAdmin().getAddresses());
        return executor;
    }
}
