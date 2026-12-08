package com.epm.probation.biz.domain;

import com.epm.probation.biz.domain.BatchAdjustValidator.Validation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 批量调整入参校验测试
 */
class BatchAdjustValidatorTest {

    @Test
    @DisplayName("空列表与null都被拒绝")
    void check_empty_rejected() {
        assertFalse(BatchAdjustValidator.check(null, 200).allowed());
        assertFalse(BatchAdjustValidator.check(List.of(), 200).allowed());
        assertEquals("请选择员工", BatchAdjustValidator.check(null, 200).reason());
    }

    @Test
    @DisplayName("剔除空值并按首次出现顺序去重")
    void check_duplicates_dedupedInOrder() {
        Validation result = BatchAdjustValidator.check(
                List.of("A", " ", "B", "A", "", "C"), 200);

        assertTrue(result.allowed());
        assertEquals(List.of("A", "B", "C"), result.dataIds());
    }

    @Test
    @DisplayName("超过单次上限时拒绝")
    void check_overLimit_rejected() {
        Validation result = BatchAdjustValidator.check(List.of("A", "B", "C"), 2);

        assertFalse(result.allowed());
        assertEquals("单次最多处理 2 名员工", result.reason());
        assertTrue(result.dataIds().isEmpty());
    }

    @Test
    @DisplayName("仅空白字符视为未选择")
    void check_blankOnly_rejected() {
        assertFalse(BatchAdjustValidator.check(List.of("  ", "\t"), 200).allowed());
    }
}
