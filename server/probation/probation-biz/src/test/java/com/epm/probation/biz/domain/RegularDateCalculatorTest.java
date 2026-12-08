package com.epm.probation.biz.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 转正日期算法测试
 *
 * <p>月份边界是这条链路最容易出错的地方：用「加 90 天」近似，月末入职的人会差一天，
 * 进而把环节起止、申请日、自动发起全部带偏。
 */
class RegularDateCalculatorTest {

    @Test
    @DisplayName("月末 + 3 个月：2/28 → 5/27")
    void plusMonthsMinusOneDay_monthEnd() {
        assertEquals(LocalDate.of(2026, 5, 27),
                RegularDateCalculator.plusMonthsMinusOneDay(LocalDate.of(2026, 2, 28), 3));
    }

    @Test
    @DisplayName("大月 31 号 + 3 个月落到小月末：1/31 → 4/30")
    void plusMonthsMinusOneDay_clampToMonthEnd() {
        assertEquals(LocalDate.of(2026, 4, 30),
                RegularDateCalculator.plusMonthsMinusOneDay(LocalDate.of(2026, 1, 31), 3));
    }

    @Test
    @DisplayName("1 号 +N 个月上推为前一月月末：3/1 + 1 → 3/31")
    void plusMonthsMinusOneDay_firstDay() {
        assertEquals(LocalDate.of(2026, 3, 31),
                RegularDateCalculator.plusMonthsMinusOneDay(LocalDate.of(2026, 3, 1), 1));
    }

    @Test
    @DisplayName("常规日期：11/21 + 3 个月 → 次年 2/20")
    void plusMonthsMinusOneDay_normal() {
        assertEquals(LocalDate.of(2027, 2, 20),
                RegularDateCalculator.plusMonthsMinusOneDay(LocalDate.of(2026, 11, 21), 3));
    }

    @Test
    @DisplayName("试用期转正优先取任职记录的试用期结束日期")
    void regularDateForProbation_usesGivenEndDate() {
        assertEquals(LocalDate.of(2027, 1, 15),
                RegularDateCalculator.regularDateForProbation(
                        LocalDate.of(2026, 10, 16), LocalDate.of(2027, 1, 15)));
    }

    @Test
    @DisplayName("试用期结束日期缺失时按兜底月数推算")
    void regularDateForProbation_fallback() {
        assertEquals(LocalDate.of(2027, 2, 20),
                RegularDateCalculator.regularDateForProbation(LocalDate.of(2026, 11, 21), null));
    }

    @Test
    @DisplayName("实习生按方案月数推算，月数缺失返回 null")
    void regularDateForIntern_byPassMonths() {
        assertEquals(LocalDate.of(2027, 5, 31),
                RegularDateCalculator.regularDateForIntern(LocalDate.of(2027, 3, 1), 3));
        assertNull(RegularDateCalculator.regularDateForIntern(LocalDate.of(2027, 3, 1), null));
        assertNull(RegularDateCalculator.regularDateForIntern(LocalDate.of(2027, 3, 1), 0));
    }

    @Test
    @DisplayName("申请日＝预计转正日 − 提前天数")
    void applyDate_minusApplyDays() {
        assertEquals(LocalDate.of(2027, 2, 13),
                RegularDateCalculator.applyDate(LocalDate.of(2027, 2, 20), 7));
    }

    @Test
    @DisplayName("环节起止：入职基准向后加、转正基准向前减")
    void offset_bothDirections() {
        LocalDate base = LocalDate.of(2026, 11, 21);

        assertEquals(LocalDate.of(2026, 11, 24), RegularDateCalculator.offset(base, 3, true));
        assertEquals(LocalDate.of(2026, 11, 18), RegularDateCalculator.offset(base, 3, false));
    }

    @Test
    @DisplayName("环节初始状态：已到开始日期为进行中，未来为待开始")
    void nodeStatusOnCreate() {
        LocalDate today = LocalDate.of(2026, 11, 21);

        assertEquals(2, RegularDateCalculator.nodeStatusOnCreate(LocalDate.of(2026, 11, 21), today));
        assertEquals(2, RegularDateCalculator.nodeStatusOnCreate(LocalDate.of(2026, 11, 1), today));
        assertEquals(1, RegularDateCalculator.nodeStatusOnCreate(LocalDate.of(2026, 11, 22), today));
    }
}
