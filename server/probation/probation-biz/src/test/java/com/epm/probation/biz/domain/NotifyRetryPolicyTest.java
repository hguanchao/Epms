package com.epm.probation.biz.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 通知重试策略测试
 */
class NotifyRetryPolicyTest {

    private static final long MINUTE = 60_000L;

    @Test
    @DisplayName("指数退避：1、2、4 分钟")
    void nextRetryTime_exponentialBackoff() {
        Date now = new Date(1_700_000_000_000L);

        assertEquals(now.getTime() + MINUTE, NotifyRetryPolicy.nextRetryTime(1, now).getTime());
        assertEquals(now.getTime() + 2 * MINUTE, NotifyRetryPolicy.nextRetryTime(2, now).getTime());
        assertEquals(now.getTime() + 4 * MINUTE, NotifyRetryPolicy.nextRetryTime(3, now).getTime());
    }

    @Test
    @DisplayName("达到上限判死信")
    void shouldDead_byMaxRetry() {
        assertFalse(NotifyRetryPolicy.shouldDead(2, 3));
        assertTrue(NotifyRetryPolicy.shouldDead(3, 3));
    }
}
