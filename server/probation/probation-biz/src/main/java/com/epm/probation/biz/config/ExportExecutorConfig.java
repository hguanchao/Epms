package com.epm.probation.biz.config;

import com.epm.common.security.concurrent.AuthContextTaskDecorator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 导出线程池
 *
 * <p>与 Web 容器线程池隔离，避免大文件导出占满请求线程。
 *
 * <p>池线程没有请求上下文，靠 {@link AuthContextTaskDecorator} 把发起人会话带进来：
 * 导出要按发起人的数据范围取数，拿不到会话就会导出空结果。
 */
@Configuration
public class ExportExecutorConfig {

    @Bean("exportExecutor")
    public ThreadPoolTaskExecutor exportExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("epms-export-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setTaskDecorator(new AuthContextTaskDecorator());
        executor.initialize();
        return executor;
    }
}
