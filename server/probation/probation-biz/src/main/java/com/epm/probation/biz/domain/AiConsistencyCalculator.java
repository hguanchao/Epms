package com.epm.probation.biz.domain;

import com.epm.common.core.utils.ObjUtil;
import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.ConsistencyEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;

/**
 * AI 建议与转正结论一致性计算【设计 4.9.4】
 *
 * <p>纯函数、派生字段，查询时算不落库——落库会与 {@code ai_result}、
 * {@code probation_status} 产生第三份真相，两处任一被修正就会出现脏一致性。
 * 代价是列表筛选要走子查询，已评估可接受。
 */
public final class AiConsistencyCalculator {

    private AiConsistencyCalculator() {
    }

    /**
     * 计算一致性
     *
     * @param aiResult        AI 建议；可为空，等同未评估
     * @param probationStatus 实际转正状态；可为空，按试用中处理
     * @return 一致性枚举
     */
    public static ConsistencyEnum calculate(Integer aiResult, Integer probationStatus) {
        // 试用中或未出结论：未评估（顺序在前，覆盖所有其他组合）
        if (probationStatus == null
                || ObjUtil.equals(probationStatus, ProbationStatusEnum.PROBATION.getCode())) {
            return ConsistencyEnum.UN_EVALUATED;
        }
        AiResultEnum result = AiResultEnum.of(aiResult);
        if (result == null || result == AiResultEnum.UN_EVALUATED) {
            return ConsistencyEnum.UN_EVALUATED;
        }
        if (result == AiResultEnum.NOT_REQUIRED) {
            return ConsistencyEnum.NOT_REQUIRED;
        }
        boolean aiPassed = result == AiResultEnum.PASSED;
        boolean actualPassed = ObjUtil.equals(probationStatus, ProbationStatusEnum.PASSED.getCode());
        return aiPassed == actualPassed ? ConsistencyEnum.CONSISTENT : ConsistencyEnum.INCONSISTENT;
    }
}
