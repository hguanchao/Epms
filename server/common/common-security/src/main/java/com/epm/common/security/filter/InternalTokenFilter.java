package com.epm.common.security.filter;

import com.epm.common.core.http.R;
import com.epm.common.core.utils.JsonUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.security.config.props.SecurityProperties;
import com.epm.common.security.constant.AuthConst;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import static com.epm.common.core.http.HttpStatus.UN_AUTHORIZED;

/**
 * 服务间内部接口校验
 *
 * <p>网关的 {@code InternalPathFilter} 只保证外部请求到不了 {@code /internal/**}；
 * 服务端口本身一旦被直连（容器编排失误、端口映射过宽、内网横向移动），这道防线就不存在了。
 * 这里再要求一个服务间共享令牌，作为第二道防线。
 *
 * <p>只注册在 {@code /internal/*}：登录、回调这类对外放行路径不受影响。
 */
public class InternalTokenFilter implements Filter {

    private final SecurityProperties properties;

    /**
     * 构造内部接口校验过滤器
     *
     * @param properties 安全配置
     */
    public InternalTokenFilter(SecurityProperties properties) {
        this.properties = properties;
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;
        String actual = request.getHeader(AuthConst.INTERNAL_TOKEN_HEADER);
        if (!matches(actual)) {
            response.setStatus(UN_AUTHORIZED.getCode());
            response.setHeader(HttpHeaders.CONTENT_TYPE, "application/json;charset=UTF-8");
            response.getWriter().print(JsonUtil.toJson(R.fail(UN_AUTHORIZED, "内部接口令牌无效")));
            return;
        }
        chain.doFilter(request, response);
    }

    /**
     * 常量时间比较，避免按字符逐位比较带来的时间侧信道
     *
     * @param actual 请求头中的令牌
     * @return 是否匹配
     */
    private boolean matches(String actual) {
        String expected = properties.getInternalToken();
        if (StrUtil.isBlank(actual) || StrUtil.isBlank(expected)) {
            return false;
        }
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }
}
