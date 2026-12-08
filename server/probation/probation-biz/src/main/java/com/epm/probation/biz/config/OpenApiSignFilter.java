package com.epm.probation.biz.config;

import com.epm.common.core.http.HttpStatus;
import com.epm.common.core.http.R;
import com.epm.common.core.utils.JsonUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.constant.OpenApiConst;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

/**
 * 开放接口签名校验
 *
 * <p>只作用于 {@code /open/*}。为什么不复用 {@code common-security} 的 AuthFilter：
 * 那个过滤器认的是用户会话令牌，服务器间调用没有会话，直接放行又等于匿名可写。
 * 因此这里单独做签名，并在 {@code epm.security.exclude-path} 放行 {@code /open/**}——
 * 两件事必须成对出现，漏了后者请求到不了这里，漏了前者则变成了无鉴权的开放接口。
 *
 * <p>签名原文是 {@code appId + timestamp + nonce + rawBody}，与基座侧约定见设计 8.1。
 * 校验顺序固定为「必填头 → 时间窗 → 验签 → nonce」，先做无状态校验，
 * 避免无效请求写 Redis。
 */
@Slf4j
public class OpenApiSignFilter extends OncePerRequestFilter {

    private final OpenApiProperties properties;

    private final NonceGuard nonceGuard;

    /**
     * 构造签名过滤器
     *
     * @param properties 开放接口配置
     * @param nonceGuard nonce 消费器
     */
    public OpenApiSignFilter(OpenApiProperties properties, NonceGuard nonceGuard) {
        if (properties.isEnabled()
                && (StrUtil.isBlank(properties.getAppId()) || StrUtil.isBlank(properties.getAppSecret()))) {
            // 开启校验却没配密钥，等于所有请求都会失败，早点启动失败比上线后逐个 401 排查好
            throw new IllegalStateException("开放接口已启用，但 epm.open-api.app-id / app-secret 未配置");
        }
        this.properties = properties;
        this.nonceGuard = nonceGuard;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!properties.isEnabled()) {
            chain.doFilter(request, response);
            return;
        }
        String appId = request.getHeader(OpenApiConst.HEADER_APP_ID);
        String timestampText = request.getHeader(OpenApiConst.HEADER_TIMESTAMP);
        String nonce = request.getHeader(OpenApiConst.HEADER_NONCE);
        String sign = request.getHeader(OpenApiConst.HEADER_SIGN);
        if (StrUtil.isBlank(appId) || StrUtil.isBlank(timestampText)
                || StrUtil.isBlank(nonce) || StrUtil.isBlank(sign)) {
            reject(response, "缺少签名头：X-App-Id / X-Timestamp / X-Nonce / X-Sign");
            return;
        }
        if (!ObjUtil.equals(appId, properties.getAppId())) {
            reject(response, "X-App-Id 未授权");
            return;
        }
        long timestamp;
        try {
            timestamp = Long.parseLong(timestampText);
        } catch (NumberFormatException e) {
            reject(response, "X-Timestamp 必须是毫秒时间戳");
            return;
        }
        long drift = Math.abs(System.currentTimeMillis() - timestamp);
        if (drift > properties.getTimestampWindowSeconds() * 1000L) {
            reject(response, "请求时间戳超出允许窗口");
            return;
        }
        // 先看声明的长度，避免超大报文先被读进内存再判断；chunked 无长度时靠读后的二次校验兜底
        if (request.getContentLengthLong() > properties.getMaxBodyBytes()) {
            reject(response, "报文超过大小上限");
            return;
        }
        byte[] body = request.getInputStream().readAllBytes();
        if (body.length > properties.getMaxBodyBytes()) {
            reject(response, "报文超过大小上限");
            return;
        }
        String expected = sign(appId + timestampText + nonce + new String(body, StandardCharsets.UTF_8));
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                sign.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8))) {
            log.warn("开放接口验签失败，appId={}，path={}", appId, request.getRequestURI());
            reject(response, "签名校验失败");
            return;
        }
        Boolean accepted = nonceGuard.consume(appId + ":" + nonce, properties.getNonceTtlSeconds());
        if (Boolean.FALSE.equals(accepted)) {
            reject(response, "重复的 X-Nonce，请求可能被重放");
            return;
        }
        if (accepted == null) {
            // 存储不可用时不能把基座推送全挡死：时间窗已把重放限制在几分钟内，这里降级放行
            log.warn("nonce 存储不可用，本次跳过防重放校验，appId={}", appId);
        }
        chain.doFilter(new CachedBodyRequest(request, body), response);
    }

    /**
     * 计算签名
     *
     * @param content 待签名原文
     * @return 小写十六进制签名
     */
    private String sign(String content) {
        try {
            Mac mac = Mac.getInstance(OpenApiConst.SIGN_ALGORITHM);
            mac.init(new SecretKeySpec(properties.getAppSecret().getBytes(StandardCharsets.UTF_8),
                    OpenApiConst.SIGN_ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("开放接口签名失败", e);
        }
    }

    /**
     * 输出拒绝响应
     *
     * @param response 响应
     * @param message  提示
     * @throws IOException 写出失败
     */
    private void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.UN_AUTHORIZED.getCode());
        response.setHeader(HttpHeaders.CONTENT_TYPE, "application/json;charset=UTF-8");
        response.getWriter().print(JsonUtil.toJson(R.fail(HttpStatus.UN_AUTHORIZED, message)));
    }

    /**
     * 可重复读的请求包装
     *
     * <p>验签必须先把 body 读出来，而原生 {@code HttpServletRequest} 的流只能读一次，
     * controller 再读就空了。Spring 的 {@code ContentCachingRequestWrapper} 也不行——
     * 它把同一个 {@code ServletInputStream} 实例缓存在字段里，第二次拿到的是已读完的流。
     */
    private static class CachedBodyRequest extends HttpServletRequestWrapper {

        private final byte[] body;

        CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream source = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return source.read();
                }

                @Override
                public int read(byte[] target, int offset, int length) {
                    return source.read(target, offset, length);
                }

                @Override
                public boolean isFinished() {
                    return source.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    // 同步读取，无需监听回调
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(new ByteArrayInputStream(body), StandardCharsets.UTF_8));
        }
    }
}
