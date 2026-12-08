package com.epm.common.web.utils;

import com.epm.common.core.constant.StrConst;
import com.epm.common.core.utils.StrUtil;
import org.springframework.util.Assert;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.util.WebUtils;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Web工具类
 */
public class WebUtil extends WebUtils {
    public static final String UN_KNOWN = "unknown";

    /**
     * IP 字面量校验：只放行数字、十六进制与分隔符，长度上限覆盖 IPv6
     *
     * <p>该值会被直接拼进 Redis 限流键，不校验就等于允许调用方控制 key 的内容与长度。
     */
    private static final Pattern IP_PATTERN = Pattern.compile("^[0-9a-fA-F:.]{2,45}$");

    /**
     * 获取 HttpServletRequest
     *
     * @return 当前请求对象
     */
    public static HttpServletRequest getRequest() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        Assert.notNull(requestAttributes, "The RequestAttributes is null");
        return ((ServletRequestAttributes) requestAttributes).getRequest();
    }

    /**
     * 获得请求header中的信息
     *
     * @param name 头信息的KEY
     * @return header值
     */
    public static String getHeader(String name) {
        return getHeader(getRequest(), name);
    }

    /**
     * 获得请求header中的信息
     *
     * @param request 请求对象{@link HttpServletRequest}
     * @param name    头信息的KEY
     * @return header值
     */
    public static String getHeader(HttpServletRequest request, String name) {
        String value = request.getHeader(name);
        if (StrUtil.isBlank(value)) {
            return StrConst.EMPTY;
        }
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    /**
     * 获取请求参数中的值
     *
     * @param name 参数名称
     * @return 参数值
     */
    public static String getParameter(String name) {
        return getParameter(getRequest(), name);
    }

    /**
     * 获取请求参数中的值
     *
     * @param request 请求体
     * @param name    参数名称
     * @return 参数值
     */
    public static String getParameter(HttpServletRequest request, String name) {
        return request.getParameter(name);
    }

    /**
     * 获取客户端ip
     *
     * <p>只取转发链的最右一跳：{@code X-Forwarded-For} 最左端由客户端自己填写，可以随便写；
     * 最右端是离服务最近的代理追加的，才是可信来源。取不到时退回连接地址。
     *
     * @param request HttpServletRequest
     * @return IP，取不到时返回 null
     */
    public static String getIp(HttpServletRequest request) {
        String forwarded = firstNonBlank(
                request.getHeader("X-Forwarded-For"),
                request.getHeader("X-Requested-For"),
                request.getHeader("Proxy-Client-IP"),
                request.getHeader("WL-Proxy-Client-IP"),
                request.getHeader("HTTP_CLIENT_IP"),
                request.getHeader("HTTP_X_FORWARDED_FOR"));
        String ip = lastIpLiteral(forwarded);
        return ip == null ? lastIpLiteral(request.getRemoteAddr()) : ip;
    }

    /**
     * 取第一个非空的头值，{@code unknown} 视为没有值
     */
    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (StrUtil.isNotBlank(value) && !UN_KNOWN.equalsIgnoreCase(value)) {
                return value;
            }
        }
        return null;
    }

    /**
     * 从转发链里取最右一个合法的 IP 字面量
     */
    private static String lastIpLiteral(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        String[] hops = value.split(",");
        for (int i = hops.length - 1; i >= 0; i--) {
            String candidate = hops[i].trim();
            if (IP_PATTERN.matcher(candidate).matches()) {
                return candidate;
            }
        }
        return null;
    }
}
