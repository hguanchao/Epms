package com.epm.gateway.filter;

import com.epm.common.core.http.R;
import com.epm.gateway.handler.GatewayExceptionHandler;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 内部接口访问控制
 *
 * <p>判定前必须先归一化路径：网关拿到的是原始路径串，直接按 {@code indexOf('/')} 切段会被
 * {@code //internal/...}、{@code /./internal/...} 这类写法绕过——过滤器看到的是
 * {@code //internal}，而下游容器归一化后仍然落到 {@code /internal}。
 * 因此这里把「中间空段 / . / ..」一律判为非法路径直接拒绝，再按归一化后的段做前缀匹配。
 */
@Component
public class InternalPathFilter implements GlobalFilter, Ordered {

    /**
     * 仅允许服务间访问的路径前缀，不含服务名前缀
     */
    private static final String INTERNAL_PREFIX = "/internal";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String normalized = normalize(exchange.getRequest().getPath().value());
        // 归一化失败说明路径里带了空段、. 或 ..，正常调用不会出现，按扫描尝试拒绝
        if (normalized == null) {
            return notFound(exchange);
        }
        // 带服务名前缀与不带前缀两种写法都要挡：/epms-xxx/internal/** 与 /internal/**
        if (isInternal(normalized) || isInternal(stripServiceName(normalized))) {
            return notFound(exchange);
        }
        return chain.filter(exchange);
    }

    /**
     * 归一化路径
     *
     * <p>只容忍首尾空段（路径以 {@code /} 开头、以 {@code /} 结尾）；中间出现空段、
     * {@code .} 或 {@code ..} 时返回 null，由调用方拒绝。
     *
     * <p>包级可见以便单测直接覆盖绕过场景。
     *
     * @param path 原始路径
     * @return 归一化后的路径，含可疑段时返回 null
     */
    String normalize(String path) {
        String[] segments = path.split("/", -1);
        List<String> parts = new ArrayList<>(segments.length);
        for (int i = 0; i < segments.length; i++) {
            String segment = segments[i];
            if (segment.isEmpty()) {
                if (i == 0 || i == segments.length - 1) {
                    continue;
                }
                return null;
            }
            if (".".equals(segment) || "..".equals(segment)) {
                return null;
            }
            // 编码后的点与斜杠同样危险：容器若开启 ALLOW_ENCODED_SLASH，%2e%2e%2f 会被解码成 ../
            if (hasEncodedSeparator(segment)) {
                return null;
            }
            parts.add(segment);
        }
        return parts.isEmpty() ? "/" : "/" + String.join("/", parts);
    }

    /**
     * 判断路径段是否含编码后的点或分隔符
     *
     * <p>只匹配 {@code %2e / %2f / %5c} 这三种转义，中文等正常的百分号编码不受影响。
     *
     * @param segment 路径段
     * @return 是否含可疑转义
     */
    private boolean hasEncodedSeparator(String segment) {
        if (segment.indexOf('%') < 0) {
            return false;
        }
        String lower = segment.toLowerCase(Locale.ROOT);
        return lower.contains("%2e") || lower.contains("%2f") || lower.contains("%5c");
    }

    /**
     * 去掉首段服务名，得到服务内部的真实路径
     *
     * @param path 已归一化的路径
     * @return 内部路径
     */
    String stripServiceName(String path) {
        int index = path.indexOf('/', 1);
        return index > 0 ? path.substring(index) : "/";
    }

    /**
     * 判断路径是否指向内部接口
     *
     * @param path 路径
     * @return 是否命中内部前缀
     */
    boolean isInternal(String path) {
        return path.equals(INTERNAL_PREFIX) || path.startsWith(INTERNAL_PREFIX + "/");
    }

    private Mono<Void> notFound(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.NOT_FOUND);
        return GatewayExceptionHandler.write(exchange.getResponse(),
                R.fail(HttpStatus.NOT_FOUND.value(), GatewayExceptionHandler.NOT_FOUND_MESSAGE));
    }

    @Override
    public int getOrder() {
        // 早于路由转发，避免请求已经打到下游服务
        return -1;
    }
}
