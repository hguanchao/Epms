package com.epm.probation.biz.config;

import com.epm.common.core.utils.JsonUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 开放接口签名过滤器测试
 *
 * <p>两件事必须同时成立：签名不对要挡住，签名对了报文还要能被 controller 再读一次。
 * 后者最容易踩坑——原生的请求流只能读一次，验签读完之后 body 就空了。
 */
class OpenApiSignFilterTest {

    private static final String APP_ID = "epms-base";

    private static final String APP_SECRET = "test-secret";

    private OpenApiSignFilter filter;

    /**
     * 初始化 Json 工具：拒绝响应要序列化成 JSON，静态 Mapper 由容器注入，
     * 这里没有 Spring 上下文，手工给一个即可（构造器只在字段为空时赋值）
     */
    @BeforeAll
    static void initJson() {
        new JsonUtil(new ObjectMapper());
    }

    @BeforeEach
    void setUp() {
        OpenApiProperties properties = new OpenApiProperties();
        properties.setAppId(APP_ID);
        properties.setAppSecret(APP_SECRET);
        filter = new OpenApiSignFilter(properties, (nonce, ttl) -> true);
    }

    @Test
    @DisplayName("签名正确时放行，且报文可被下游重复读取")
    void doFilter_validSign_passesAndBodyReadable() throws Exception {
        String body = "{\"fields\":[{\"fieldKey\":\"a\"}]}";
        MockHttpServletRequest request = signedRequest(body);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
        assertNotNull(chain.getRequest());
        assertEquals(body, new String(chain.getRequest().getInputStream().readAllBytes(), StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("缺少签名头时拒绝")
    void doFilter_missingHeader_rejected() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/open/v1/base-fields/sync");
        request.setContent("{}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
        assertNull(chain.getRequest());
    }

    @Test
    @DisplayName("签名不匹配时拒绝")
    void doFilter_wrongSign_rejected() throws Exception {
        String body = "{}";
        long timestamp = System.currentTimeMillis();
        String nonce = "nonce-wrong-sign";
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/open/v1/base-fields/sync");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        request.addHeader("X-App-Id", APP_ID);
        request.addHeader("X-Timestamp", String.valueOf(timestamp));
        request.addHeader("X-Nonce", nonce);
        request.addHeader("X-Sign", "deadbeef");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(401, response.getStatus());
    }

    @Test
    @DisplayName("时间戳超出窗口时拒绝")
    void doFilter_expiredTimestamp_rejected() throws Exception {
        String body = "{}";
        long timestamp = System.currentTimeMillis() - 10 * 60 * 1000L;
        String nonce = "nonce-expired";
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/open/v1/base-fields/sync");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        request.addHeader("X-App-Id", APP_ID);
        request.addHeader("X-Timestamp", String.valueOf(timestamp));
        request.addHeader("X-Nonce", nonce);
        request.addHeader("X-Sign", sign(APP_ID + timestamp + nonce + body));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(401, response.getStatus());
    }

    @Test
    @DisplayName("nonce 已被使用过时拒绝重放")
    void doFilter_replayedNonce_rejected() throws Exception {
        OpenApiProperties properties = new OpenApiProperties();
        properties.setAppId(APP_ID);
        properties.setAppSecret(APP_SECRET);
        OpenApiSignFilter replayFilter = new OpenApiSignFilter(properties, (nonce, ttl) -> false);
        String body = "{}";
        long timestamp = System.currentTimeMillis();
        String nonce = "nonce-replayed";
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/open/v1/base-fields/sync");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        request.addHeader("X-App-Id", APP_ID);
        request.addHeader("X-Timestamp", String.valueOf(timestamp));
        request.addHeader("X-Nonce", nonce);
        request.addHeader("X-Sign", sign(APP_ID + timestamp + nonce + body));
        MockHttpServletResponse response = new MockHttpServletResponse();

        replayFilter.doFilter(request, response, new MockFilterChain());

        assertEquals(401, response.getStatus());
    }

    @Test
    @DisplayName("nonce 存储不可用时降级放行，不阻断基座推送")
    void doFilter_nonceStoreUnavailable_passes() throws Exception {
        OpenApiProperties properties = new OpenApiProperties();
        properties.setAppId(APP_ID);
        properties.setAppSecret(APP_SECRET);
        OpenApiSignFilter degradedFilter = new OpenApiSignFilter(properties, (nonce, ttl) -> null);
        String body = "{}";
        long timestamp = System.currentTimeMillis();
        String nonce = "nonce-degraded";
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/open/v1/base-fields/sync");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        request.addHeader("X-App-Id", APP_ID);
        request.addHeader("X-Timestamp", String.valueOf(timestamp));
        request.addHeader("X-Nonce", nonce);
        request.addHeader("X-Sign", sign(APP_ID + timestamp + nonce + body));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        degradedFilter.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
        assertNotNull(chain.getRequest());
    }

    /**
     * 构造带合法签名的请求
     *
     * @param body 报文
     * @return 请求
     */
    private MockHttpServletRequest signedRequest(String body) {
        long timestamp = System.currentTimeMillis();
        String nonce = "nonce-" + timestamp;
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/open/v1/base-fields/sync");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        request.addHeader("X-App-Id", APP_ID);
        request.addHeader("X-Timestamp", String.valueOf(timestamp));
        request.addHeader("X-Nonce", nonce);
        request.addHeader("X-Sign", sign(APP_ID + timestamp + nonce + body));
        return request;
    }

    /**
     * 计算签名，口径与过滤器一致
     *
     * @param content 签名原文
     * @return 小写十六进制签名
     */
    private String sign(String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(APP_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
