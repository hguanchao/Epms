package com.epm.probation.api.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

/**
 * 通知对象枚举的解析与校验测试
 *
 * <p>通知对象以逗号串落库，解析必须同时满足两种相反的要求：
 * 展示时宽容（历史脏值不能让整条模板读不出来），提交时严格（非法码值必须挡住）。
 */
class NotifyTargetEnumTest {

    @Test
    @DisplayName("解析正常码值串_保持顺序并去重")
    void 解析正常码值串_保持顺序并去重() {
        List<NotifyTargetEnum> targets = NotifyTargetEnum.parse("3, 1,3");

        assertEquals(List.of(NotifyTargetEnum.DIRECT_LEADER, NotifyTargetEnum.EMPLOYEE), targets);
    }

    @Test
    @DisplayName("解析空值或空串_返回空列表")
    void 解析空值或空串_返回空列表() {
        assertTrue(NotifyTargetEnum.parse(null).isEmpty());
        assertTrue(NotifyTargetEnum.parse("  ").isEmpty());
    }

    @Test
    @DisplayName("解析含非法码值_忽略非法项而不抛异常")
    void 解析含非法码值_忽略非法项而不抛异常() {
        List<NotifyTargetEnum> targets = NotifyTargetEnum.parse("1,abc,99");

        assertEquals(List.of(NotifyTargetEnum.EMPLOYEE), targets);
    }

    @Test
    @DisplayName("校验码值串_非法值判为不合法")
    void 校验码值串_非法值判为不合法() {
        assertTrue(NotifyTargetEnum.isValid("1,2,3"));
        assertTrue(NotifyTargetEnum.isValid(null));
        assertFalse(NotifyTargetEnum.isValid("1,5"));
        assertFalse(NotifyTargetEnum.isValid("1,x"));
    }
}
