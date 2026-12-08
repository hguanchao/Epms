package com.epm.gateway.filter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 内部路径判定测试
 *
 * <p>重点是绕过场景：{@code //internal}、{@code /./internal}、{@code /../} 在过滤阶段看起来
 * 不是 {@code /internal}，但下游容器归一化后会落回内部接口。
 */
class InternalPathFilterTest {

    private final InternalPathFilter filter = new InternalPathFilter();

    @Test
    @DisplayName("双斜杠、点段、上级段与编码转义一律判为非法路径")
    void normalize_illegalSegments_returnsNull() {
        assertNull(filter.normalize("/epms-probation//internal/user/auth"));
        assertNull(filter.normalize("/epms-probation/./internal/user/auth"));
        assertNull(filter.normalize("/epms-probation/../internal/user/auth"));
        assertNull(filter.normalize("//epms-probation/internal/user/auth"));
        assertNull(filter.normalize("/epms-probation/internal/./user/auth"));
        // 容器开启 ALLOW_ENCODED_SLASH 时的写法
        assertNull(filter.normalize("/epms-probation/%2e%2e/internal/user/auth"));
        assertNull(filter.normalize("/epms-probation/internal%2fuser%2fauth"));
    }

    @Test
    @DisplayName("正常路径原样保留，尾部斜杠被去掉")
    void normalize_legalPath_keepsAsIs() {
        assertEquals("/epms-probation/internal/user/auth",
                filter.normalize("/epms-probation/internal/user/auth"));
        assertEquals("/epms-probation/internal", filter.normalize("/epms-probation/internal/"));
        assertEquals("/", filter.normalize("/"));
        assertEquals("/epms-probation/employee/pageList",
                filter.normalize("/epms-probation/employee/pageList"));
        // 中文等正常百分号编码不能被误判成转义
        assertEquals("/epms-probation/employee/%E5%BC%A0%E4%B8%89",
                filter.normalize("/epms-probation/employee/%E5%BC%A0%E4%B8%89"));
    }

    @Test
    @DisplayName("去服务名前缀后得到内部真实路径")
    void stripServiceName_removesFirstSegment() {
        assertEquals("/internal/user/auth",
                filter.stripServiceName("/epms-probation/internal/user/auth"));
        assertEquals("/", filter.stripServiceName("/epms-probation"));
    }

    @Test
    @DisplayName("内部前缀只按段匹配，不做字符串前缀匹配")
    void isInternal_matchesSegmentOnly() {
        assertTrue(filter.isInternal("/internal"));
        assertTrue(filter.isInternal("/internal/user/auth"));
        assertFalse(filter.isInternal("/internality/user/auth"));
        assertFalse(filter.isInternal("/epms-probation/internal"));
    }

    @Test
    @DisplayName("绕过写法归一化后仍能识别出内部接口")
    void bypassAttempt_stillDetected() {
        // 过滤阶段直接拒绝（normalize 返回 null）即为拦截成功
        assertNull(filter.normalize("/epms-probation//internal/user/auth"));
        // 未带服务名的直连写法由带前缀判定兜住
        assertTrue(filter.isInternal(filter.stripServiceName("/epms-probation/internal/user/auth")));
        // 普通业务路径必须放行
        String business = filter.normalize("/epms-probation/employee/adminList");
        assertFalse(filter.isInternal(business));
        assertFalse(filter.isInternal(filter.stripServiceName(business)));
    }
}
