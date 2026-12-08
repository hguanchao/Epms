package com.epm.probation.biz.config;

import com.epm.probation.api.constant.OpenApiConst;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.concurrent.TimeUnit;

/**
 * 开放接口装配
 *
 * <p>过滤器在这里显式注册而不是加 {@code @Component}：开放接口只对 {@code /open/*} 生效，
 * 注解式注册会作用到全部路径，业务接口也要跟着算一遍签名。
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(OpenApiProperties.class)
public class OpenApiConfiguration {

    /**
     * 注册开放接口签名过滤器
     *
     * @param properties 开放接口配置
     * @param nonceGuard nonce 消费器
     * @return 过滤器注册对象
     */
    @Bean
    public FilterRegistrationBean<OpenApiSignFilter> openApiSignFilterRegistration(OpenApiProperties properties,
                                                                                  NonceGuard nonceGuard) {
        FilterRegistrationBean<OpenApiSignFilter> registration =
                new FilterRegistrationBean<>(new OpenApiSignFilter(properties, nonceGuard));
        registration.setName("openApiSignFilter");
        registration.addUrlPatterns("/open/*");
        // 早于业务链路，签名不通过时连 Spring MVC 都不进
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
        return registration;
    }

    /**
     * nonce 防重放消费器
     *
     * <p>存储异常时返回 {@code null} 而不是 {@code false}：时间戳已把重放限制在几分钟窗口内，
     * 不能因为 Redis 抖动把基座推送整批拒掉。
     *
     * @param redisTemplate Redis 模板
     * @return nonce 消费器
     */
    @Bean
    public NonceGuard nonceGuard(RedisTemplate<String, Object> redisTemplate) {
        return (nonceKey, ttlSeconds) -> {
            try {
                Boolean first = redisTemplate.opsForValue().setIfAbsent(
                        OpenApiConst.NONCE_KEY_PREFIX + nonceKey, System.currentTimeMillis(),
                        ttlSeconds, TimeUnit.SECONDS);
                return Boolean.TRUE.equals(first);
            } catch (Exception e) {
                log.warn("nonce 缓存不可用，本次跳过防重放校验，key={}", nonceKey, e);
                return null;
            }
        };
    }
}
