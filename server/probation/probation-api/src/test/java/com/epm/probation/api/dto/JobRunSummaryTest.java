package com.epm.probation.api.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 跑批汇总测试
 *
 * <p>汇总文案直接写进 {@code ep_job_log.fail_reason}，是运维判断
 * 「今天跑了多少、有没有问题」的唯一入口，数值不能错位。
 */
class JobRunSummaryTest {

    @Test
    @DisplayName("失败条数大于 0 时判定为有失败")
    void hasFailure_whenFailPositive_returnsTrue() {
        assertTrue(new JobRunSummary(10, 0, 1, 0, 0, 100).hasFailure());
    }

    @Test
    @DisplayName("全部跳过不算失败")
    void hasFailure_whenOnlySkipped_returnsFalse() {
        assertFalse(new JobRunSummary(0, 10, 0, 3, 0, 100).hasFailure());
    }

    @Test
    @DisplayName("摘要按成功、跳过、失败、超期、推进、耗时的顺序输出")
    void describe_containsAllCountersInOrder() {
        String text = new JobRunSummary(12, 3, 1, 5, 4, 800).describe();
        assertEquals("自动确认 12 条，跳过 3 条，失败 1 条，标记超期 5 条，推进进行中 4 条，耗时 800 ms", text);
    }
}
