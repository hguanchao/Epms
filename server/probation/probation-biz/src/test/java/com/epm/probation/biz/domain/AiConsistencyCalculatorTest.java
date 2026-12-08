package com.epm.probation.biz.domain;

import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.ConsistencyEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * AI 建议一致性计算单测
 */
class AiConsistencyCalculatorTest {

    @Test
    @DisplayName("通过加已通过判为一致")
    void calculate_passedAndPassed_consistent() {
        assertEquals(ConsistencyEnum.CONSISTENT, calculate(AiResultEnum.PASSED, ProbationStatusEnum.PASSED));
    }

    @Test
    @DisplayName("不通过加未通过判为一致")
    void calculate_failedAndFailed_consistent() {
        assertEquals(ConsistencyEnum.CONSISTENT, calculate(AiResultEnum.FAILED, ProbationStatusEnum.FAILED));
    }

    @Test
    @DisplayName("通过但实际未通过判为不一致")
    void calculate_passedButFailed_inconsistent() {
        assertEquals(ConsistencyEnum.INCONSISTENT, calculate(AiResultEnum.PASSED, ProbationStatusEnum.FAILED));
    }

    @Test
    @DisplayName("不通过但实际通过判为不一致")
    void calculate_failedButPassed_inconsistent() {
        assertEquals(ConsistencyEnum.INCONSISTENT, calculate(AiResultEnum.FAILED, ProbationStatusEnum.PASSED));
    }

    @Test
    @DisplayName("不涉及判为不涉及")
    void calculate_notRequired_notRequired() {
        assertEquals(ConsistencyEnum.NOT_REQUIRED,
                calculate(AiResultEnum.NOT_REQUIRED, ProbationStatusEnum.PASSED));
    }

    @Test
    @DisplayName("试用中无论AI结果都判未评估")
    void calculate_stillProbation_unEvaluated() {
        assertEquals(ConsistencyEnum.UN_EVALUATED,
                calculate(AiResultEnum.PASSED, ProbationStatusEnum.PROBATION));
    }

    @Test
    @DisplayName("AI未评估时判未评估")
    void calculate_aiUnEvaluated_unEvaluated() {
        assertEquals(ConsistencyEnum.UN_EVALUATED,
                calculate(AiResultEnum.UN_EVALUATED, ProbationStatusEnum.PASSED));
    }

    @Test
    @DisplayName("状态为空按试用中处理")
    void calculate_nullStatus_unEvaluated() {
        assertEquals(ConsistencyEnum.UN_EVALUATED, calculate(AiResultEnum.PASSED, null));
    }

    private ConsistencyEnum calculate(AiResultEnum result, ProbationStatusEnum status) {
        return AiConsistencyCalculator.calculate(result == null ? null : result.getCode(),
                status == null ? null : status.getCode());
    }
}
