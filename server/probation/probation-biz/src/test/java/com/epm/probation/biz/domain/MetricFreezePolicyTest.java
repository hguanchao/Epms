package com.epm.probation.biz.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 考核数据冻结判定测试
 *
 * <p>冻结的是「数据类别」不是「员工」：出分后仅被指标计分引用的数据冻结，
 * 仅被标准/传值引用的数据照常更新，组合来源（1,2）按冻结处理。
 */
class MetricFreezePolicyTest {

    private static final BigDecimal SCORE = new BigDecimal("85.00");

    @Test
    @DisplayName("未出分时全部数据可更新")
    void isFrozen_noScore_returnsFalse() {
        assertFalse(MetricFreezePolicy.isFrozen(null, "1"));
    }

    @Test
    @DisplayName("出分后被指标计分引用的数据冻结")
    void isFrozen_metricSource_returnsTrue() {
        assertTrue(MetricFreezePolicy.isFrozen(SCORE, "1"));
    }

    @Test
    @DisplayName("出分后仅被转正标准引用的数据仍可更新")
    void isFrozen_standardOnly_returnsFalse() {
        assertFalse(MetricFreezePolicy.isFrozen(SCORE, "2"));
    }

    @Test
    @DisplayName("出分后仅被流程传值引用的数据仍可更新")
    void isFrozen_valueMapOnly_returnsFalse() {
        assertFalse(MetricFreezePolicy.isFrozen(SCORE, "4"));
    }

    @Test
    @DisplayName("同时被指标和标准引用的数据冻结")
    void isFrozen_mixedSources_returnsTrue() {
        assertTrue(MetricFreezePolicy.isFrozen(SCORE, "2,1"));
        assertTrue(MetricFreezePolicy.isFrozen(SCORE, "1,2,4"));
    }

    @Test
    @DisplayName("来源为空或格式含空格时判不冻结")
    void isFrozen_blankOrUnknown_returnsFalse() {
        assertFalse(MetricFreezePolicy.isFrozen(SCORE, null));
        assertFalse(MetricFreezePolicy.isFrozen(SCORE, "  "));
        assertFalse(MetricFreezePolicy.isFrozen(SCORE, "11"));
        assertTrue(MetricFreezePolicy.isFrozen(SCORE, " 1 "));
    }
}
