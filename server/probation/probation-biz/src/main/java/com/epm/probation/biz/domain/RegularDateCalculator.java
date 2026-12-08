package com.epm.probation.biz.domain;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * 转正相关日期算法
 *
 * <p>两套口径不能混：
 * <ul>
 *   <li>试用期转正：预计转正时间＝试用期结束时间，由任职记录带过来，不做月份推算；</li>
 *   <li>实习生通过考核期：「入职后 N 个月」，按需求 4.3.1 的「月份＋N 后日数−1」算。</li>
 * </ul>
 *
 * <p>月份必须用 {@link YearMonth} 处理，不能用「加 90 天」近似——月末边界会差一天。
 */
public final class RegularDateCalculator {

    /**
     * 试用期转正兜底月数
     *
     * <p>任职记录未带试用期结束日期时使用。这是一个**待确认口径**（QD-27）：
     * 需求只说「固定同试用期结束时间」，没说这个时间怎么来。兜底只为让环节能生成，
     * 确认后应从推送报文取真实值。
     */
    public static final int DEFAULT_PROBATION_MONTHS = 3;

    private RegularDateCalculator() {
    }

    /**
     * 试用期转正的预计转正时间
     *
     * @param startDate        入职日期
     * @param probationEndDate 任职记录带的试用期结束日期
     * @return 预计转正日期
     */
    public static LocalDate regularDateForProbation(LocalDate startDate, LocalDate probationEndDate) {
        if (probationEndDate != null) {
            return probationEndDate;
        }
        return plusMonthsMinusOneDay(startDate, DEFAULT_PROBATION_MONTHS);
    }

    /**
     * 实习生通过考核期的预计转正时间
     *
     * @param startDate  入职日期
     * @param passMonths 方案配置的月数
     * @return 预计转正日期；月数缺失返回 null
     */
    public static LocalDate regularDateForIntern(LocalDate startDate, Integer passMonths) {
        if (startDate == null || passMonths == null || passMonths <= 0) {
            return null;
        }
        return plusMonthsMinusOneDay(startDate, passMonths);
    }

    /**
     * 「月份 + N 后日数 − 1」
     *
     * <p>例：2/28 + 3 → 5/27；1/31 + 3 → 4/30；3/1 + 1 → 3/31。
     *
     * @param startDate 起始日期
     * @param months    月数
     * @return 计算结果
     */
    public static LocalDate plusMonthsMinusOneDay(LocalDate startDate, int months) {
        if (startDate == null) {
            return null;
        }
        YearMonth target = YearMonth.from(startDate).plusMonths(months);
        int day = startDate.getDayOfMonth() - 1;
        if (day == 0) {
            // 1 号往前推一天落到上月末
            return target.atDay(1).minusDays(1);
        }
        return target.atDay(Math.min(day, target.lengthOfMonth()));
    }

    /**
     * 转正申请日期＝预计转正日期 − 提前天数
     *
     * @param regularDate 预计转正日期
     * @param applyDays   转正前 X 天
     * @return 申请日期；任一参数缺失返回 null
     */
    public static LocalDate applyDate(LocalDate regularDate, Integer applyDays) {
        if (regularDate == null || applyDays == null) {
            return null;
        }
        return regularDate.minusDays(applyDays);
    }

    /**
     * 按偏移天数推算
     *
     * @param base    基准日期
     * @param offset  偏移天数
     * @param forward true 向后加、false 向前减
     * @return 推算日期；参数缺失返回 null
     */
    public static LocalDate offset(LocalDate base, Integer offset, boolean forward) {
        if (base == null || offset == null) {
            return null;
        }
        return forward ? base.plusDays(offset) : base.minusDays(offset);
    }

    /**
     * 环节初始状态：已到开始日期即进行中，否则待开始
     *
     * @param startDate 环节开始日期
     * @param today     当前日期
     * @return 1待开始 / 2进行中
     */
    public static int nodeStatusOnCreate(LocalDate startDate, LocalDate today) {
        return startDate != null && !startDate.isAfter(today) ? 2 : 1;
    }
}
