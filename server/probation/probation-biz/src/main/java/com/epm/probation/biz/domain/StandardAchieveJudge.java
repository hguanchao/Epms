package com.epm.probation.biz.domain;

import com.epm.common.core.constant.IntConst;
import com.epm.probation.api.dto.StandardAchieveResult;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;
import com.epm.probation.api.enums.StandardAchieveEnum;
import com.epm.probation.api.vo.SchemeStandardCondVO;
import com.epm.probation.api.vo.SchemeStandardVO;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 转正标准达成判定【设计 4.9.4、5.4(6)】
 *
 * <p>纯函数：只吃方案标准（含冻结的条件阈值）与员工考核数据，不查表、不落库。
 * 标准达成与否与 AI 评价配置开关无关【L-16】；无标准时结论是「不涉及」而不是
 * 「通过」——空标准被判成达标会让 AI 结论失真。
 */
public final class StandardAchieveJudge {

    private StandardAchieveJudge() {
    }

    /**
     * 判定全部标准
     *
     * @param standards 方案标准列表
     * @param values    员工考核数据，按 metricCode 索引
     * @return 判定结果；标准列表为空时返回「不涉及」
     */
    public static StandardAchieveResult judge(List<SchemeStandardVO> standards,
                                              Map<String, EmpMetricValue> values) {
        if (standards == null || standards.isEmpty()) {
            return StandardAchieveResult.notRequired();
        }
        Map<Long, StandardAchieveEnum> achieves = new LinkedHashMap<>();
        for (SchemeStandardVO standard : standards) {
            if (standard == null || standard.getId() == null) {
                continue;
            }
            achieves.put(standard.getId(), judgeOne(standard, values));
        }
        return StandardAchieveResult.of(achieves);
    }

    /**
     * 判定单条标准
     *
     * <p>条件为空按未达成处理（配置期会拦，这里兜底）；缺值条件不满足，
     * 与汇算口径一致——「未取到」和「取到空值」都不算达成。
     *
     * @param standard 标准
     * @param values   考核数据
     * @return 达成状态
     */
    private static StandardAchieveEnum judgeOne(SchemeStandardVO standard,
                                                Map<String, EmpMetricValue> values) {
        List<SchemeStandardCondVO> conds = standard.getConds();
        if (conds == null || conds.isEmpty()) {
            return StandardAchieveEnum.NOT_ACHIEVED;
        }
        boolean requireAll = SatisfyModeEnum.ANY != standard.getSatisfyMode();
        for (SchemeStandardCondVO cond : conds) {
            if (cond == null) {
                if (requireAll) {
                    return StandardAchieveEnum.NOT_ACHIEVED;
                }
                continue;
            }
            EmpMetricValue value = values == null ? null : values.get(cond.getMetricCode());
            boolean hit = match(cond, value);
            if (requireAll && !hit) {
                return StandardAchieveEnum.NOT_ACHIEVED;
            }
            if (!requireAll && hit) {
                return StandardAchieveEnum.ACHIEVED;
            }
        }
        return requireAll ? StandardAchieveEnum.ACHIEVED : StandardAchieveEnum.NOT_ACHIEVED;
    }

    /**
     * 判定单个条件
     *
     * @param cond  条件
     * @param value 考核数据
     * @return true 表示条件成立
     */
    private static boolean match(SchemeStandardCondVO cond, EmpMetricValue value) {
        if (value == null || !IntConst.ONE.equals(value.getHasValue())) {
            return false;
        }
        CompareOperatorEnum operator = cond.getOperator();
        if (operator == null) {
            return false;
        }
        if (operator.isNumeric()) {
            BigDecimal actual = value.getNumValue();
            BigDecimal threshold = cond.getThresholdNum();
            if (actual == null || threshold == null) {
                return false;
            }
            int cmp = actual.compareTo(threshold);
            return switch (operator) {
                case GT -> cmp > 0;
                case GE -> cmp >= 0;
                case LT -> cmp < 0;
                case LE -> cmp <= 0;
                case EQ -> cmp == 0;
                case NE -> cmp != 0;
                default -> false;
            };
        }
        String actual = value.getTextValue();
        String threshold = cond.getThresholdText();
        if (actual == null || actual.isBlank() || threshold == null) {
            return false;
        }
        boolean equal = actual.trim().equals(threshold.trim());
        return operator == CompareOperatorEnum.TEXT_EQ ? equal : !equal;
    }
}
