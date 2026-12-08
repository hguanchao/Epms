package com.epm.common.security.config;

import com.epm.common.security.aspect.PreAuthorizeAspect;
import com.epm.common.security.config.props.SecurityProperties;
import com.epm.common.security.filter.AuthFilter;
import com.epm.common.security.filter.InternalTokenFilter;
import com.epm.common.security.utils.AuthUtil;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;

/**
 * Security自动配置。
 *
 * <p>鉴权过滤器改为显式注册，既不必依赖使用方的包扫描，也便于控制生效路径与替换方式。
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties({SecurityProperties.class})
@Import(AuthUtil.class)
public class SecurityConfiguration {

    /**
     * 内部接口令牌过滤器注册
     *
     * <p>只挂在 {@code /internal/*}：登录、回调等对外放行路径不受影响。
     *
     * @param properties 安全配置
     * @return 过滤器注册对象
     */
    @Bean
    @ConditionalOnMissingBean(name = "internalTokenFilterRegistration")
    public FilterRegistrationBean<InternalTokenFilter> internalTokenFilterRegistration(SecurityProperties properties) {
        FilterRegistrationBean<InternalTokenFilter> registration =
                new FilterRegistrationBean<>(new InternalTokenFilter(properties));
        registration.addUrlPatterns("/internal/*");
        // 早于鉴权过滤器：内部接口本就不带会话令牌，先判服务间令牌
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }

    /**
     * 鉴权过滤器注册
     *
     * @param properties 安全配置
     * @return 过滤器注册对象
     */
    @Bean
    @ConditionalOnMissingBean(name = "authFilterRegistration")
    public FilterRegistrationBean<AuthFilter> authFilterRegistration(SecurityProperties properties) {
        FilterRegistrationBean<AuthFilter> registration = new FilterRegistrationBean<>(new AuthFilter(properties));
        registration.addUrlPatterns("/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
        return registration;
    }

    /**
     * 接口权限校验切面注册
     *
     * <p>与过滤器同样显式注册，不依赖使用方的包扫描。
     *
     * @return 权限校验切面
     */
    @Bean
    @ConditionalOnMissingBean
    public PreAuthorizeAspect preAuthorizeAspect() {
        return new PreAuthorizeAspect();
    }
}
