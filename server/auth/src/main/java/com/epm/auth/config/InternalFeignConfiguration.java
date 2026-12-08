package com.epm.auth.config;

import com.epm.common.security.config.props.SecurityProperties;
import com.epm.common.security.constant.AuthConst;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 服务间调用配置
 *
 * <p>内部接口除了网关拦截，还要求带服务间令牌。所有 Feign 调用统一在这里补头，
 * 避免每个调用方各自记得加。
 */
@Configuration
public class InternalFeignConfiguration {

    /**
     * 内部接口令牌请求头
     *
     * @param properties 安全配置
     * @return Feign 请求拦截器
     */
    @Bean
    public RequestInterceptor internalTokenInterceptor(SecurityProperties properties) {
        return template -> template.header(AuthConst.INTERNAL_TOKEN_HEADER, properties.getInternalToken());
    }
}
