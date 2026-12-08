package com.epm.probation.biz.domain;

import com.epm.probation.api.dto.VerifyOutcome;
import com.epm.probation.api.entity.EmpKeyMetric;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.enums.VerifyStatusEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 考核数据完整性校验测试
 *
 * <p>核心断言：两次独立校验合并成一个员工级状态；只有异常类别才出现在阻断文案里；
 * 「不考核」按有值处理。
 */
class MetricCompletenessCheckerTest {

    @Test
    @DisplayName("指标类与标准类都有值时合并为正常")
    void check_allPresent_normal() {
        VerifyOutcome outcome = MetricCompletenessChecker.check(
                List.of(key("A01", "1"), key("A02", "2")),
                Map.of("A01", valued("A01"), "A02", valued("A02")), true);

        assertEquals(VerifyStatusEnum.NORMAL, outcome.overall());
        assertTrue(outcome.missingMetricCodes().isEmpty());
        assertTrue(outcome.missingStandardCodes().isEmpty());
        assertNull(outcome.blockMessage());
    }

    @Test
    @DisplayName("指标类缺值时合并异常，文案指向评估数据")
    void check_metricMissing_abnormal() {
        VerifyOutcome outcome = MetricCompletenessChecker.check(
                List.of(key("A01", "1"), key("A02", "2")),
                Map.of("A02", valued("A02")), true);

        assertEquals(VerifyStatusEnum.ABNORMAL, outcome.metric());
        assertEquals(VerifyStatusEnum.NORMAL, outcome.standard());
        assertEquals(VerifyStatusEnum.ABNORMAL, outcome.overall());
        assertEquals(List.of("A01"), outcome.missingMetricCodes());
        assertEquals("请先完善试用期评估考核数据", outcome.blockMessage());
    }

    @Test
    @DisplayName("标准类缺值时合并异常，文案指向转正标准数据")
    void check_standardMissing_abnormal() {
        VerifyOutcome outcome = MetricCompletenessChecker.check(
                List.of(key("A01", "1"), key("A02", "2")),
                Map.of("A01", valued("A01")), true);

        assertEquals(VerifyStatusEnum.NORMAL, outcome.metric());
        assertEquals(VerifyStatusEnum.ABNORMAL, outcome.standard());
        assertEquals("请先完善转正标准考核数据", outcome.blockMessage());
    }

    @Test
    @DisplayName("两类都缺值时文案同时列出两条提示")
    void check_bothMissing_bothMessages() {
        VerifyOutcome outcome = MetricCompletenessChecker.check(
                List.of(key("A01", "1"), key("A02", "2")), Map.of(), true);

        assertEquals("请先完善试用期评估考核数据；请先完善转正标准考核数据", outcome.blockMessage());
    }

    @Test
    @DisplayName("未设评估事项时只校验标准类")
    void check_withoutMetric_skipsMetric() {
        VerifyOutcome outcome = MetricCompletenessChecker.check(
                List.of(key("A01", "1"), key("A02", "2")),
                Map.of("A02", valued("A02")), false);

        assertNull(outcome.metric());
        assertEquals(VerifyStatusEnum.NORMAL, outcome.overall());
    }

    @Test
    @DisplayName("没有关键数据时视为正常，不能凭空判异常")
    void check_noKeyMetrics_normal() {
        VerifyOutcome outcome = MetricCompletenessChecker.check(List.of(), Map.of(), true);

        assertEquals(VerifyStatusEnum.NORMAL, outcome.overall());
    }

    @Test
    @DisplayName("has_value=0 算缺失；剔除名单的不考核算有值")
    void check_emptyFlagVersusNoAssessment() {
        EmpMetricValue empty = valued("A01");
        empty.setHasValue(0);
        VerifyOutcome missing = MetricCompletenessChecker.check(List.of(key("A01", "1")),
                Map.of("A01", empty), true);
        assertEquals(List.of("A01"), missing.missingMetricCodes());

        EmpMetricValue excluded = new EmpMetricValue();
        excluded.setMetricCode("A01");
        excluded.setTextValue("不考核");
        excluded.setHasValue(1);
        VerifyOutcome present = MetricCompletenessChecker.check(List.of(key("A01", "1")),
                Map.of("A01", excluded), true);
        assertEquals(VerifyStatusEnum.NORMAL, present.overall());
    }

    @Test
    @DisplayName("同一数据同时被指标和标准引用时两处都记缺失")
    void check_mixedSources_missingInBoth() {
        VerifyOutcome outcome = MetricCompletenessChecker.check(
                List.of(key("A01", "1,2")), Map.of(), true);

        assertEquals(List.of("A01"), outcome.missingMetricCodes());
        assertEquals(List.of("A01"), outcome.missingStandardCodes());
    }

    /**
     * 构造关键数据引用
     *
     * @param code        编码
     * @param sourceTypes 来源位
     * @return 关键数据引用
     */
    private EmpKeyMetric key(String code, String sourceTypes) {
        EmpKeyMetric keyMetric = new EmpKeyMetric();
        keyMetric.setMetricCode(code);
        keyMetric.setSourceTypes(sourceTypes);
        return keyMetric;
    }

    /**
     * 构造有值的考核数据
     *
     * @param code 编码
     * @return 考核数据
     */
    private EmpMetricValue valued(String code) {
        EmpMetricValue value = new EmpMetricValue();
        value.setMetricCode(code);
        value.setHasValue(1);
        value.setTextValue("按时完成");
        return value;
    }
}
