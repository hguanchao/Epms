package com.epm.probation.biz.domain;

import com.epm.probation.api.dto.StandardAchieveResult;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.CompareOperatorEnum;
import com.epm.probation.api.enums.SatisfyModeEnum;
import com.epm.probation.api.enums.StandardAchieveEnum;
import com.epm.probation.api.vo.SchemeStandardCondVO;
import com.epm.probation.api.vo.SchemeStandardVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 转正标准达成判定单测
 */
class StandardAchieveJudgeTest {

    @Test
    @DisplayName("无标准时结论为不涉及，而不是通过")
    void judge_noStandard_notRequired() {
        StandardAchieveResult result = StandardAchieveJudge.judge(List.of(), Map.of());

        assertEquals(AiResultEnum.NOT_REQUIRED, result.aiResult());
    }

    @Test
    @DisplayName("全部标准达成时AI结果为通过")
    void judge_allAchieved_passed() {
        SchemeStandardVO standard = standard(1L, SatisfyModeEnum.ALL, cond(90));
        Map<String, EmpMetricValue> values = Map.of("score", value("90", null, 1));

        StandardAchieveResult result = StandardAchieveJudge.judge(List.of(standard), values);

        assertEquals(AiResultEnum.PASSED, result.aiResult());
        assertEquals(StandardAchieveEnum.ACHIEVED, result.achieves().get(1L));
    }

    @Test
    @DisplayName("任一标准未达成时AI结果为不通过")
    void judge_oneFailed_failed() {
        SchemeStandardVO first = standard(1L, SatisfyModeEnum.ALL, cond(90));
        SchemeStandardVO second = standard(2L, SatisfyModeEnum.ALL, cond(95));

        StandardAchieveResult result = StandardAchieveJudge.judge(List.of(first, second),
                Map.of("score", value("92", null, 1)));

        assertEquals(AiResultEnum.FAILED, result.aiResult());
        assertEquals(StandardAchieveEnum.NOT_ACHIEVED, result.achieves().get(2L));
    }

    @Test
    @DisplayName("待判定按未达成处理")
    void judge_pending_failed() {
        SchemeStandardVO standard = standard(1L, SatisfyModeEnum.ALL, cond(90));

        StandardAchieveResult result = StandardAchieveJudge.judge(List.of(standard), Map.of());

        assertEquals(AiResultEnum.FAILED, result.aiResult());
        assertEquals(StandardAchieveEnum.NOT_ACHIEVED, result.achieves().get(1L));
    }

    @Test
    @DisplayName("任一满足模式命中一个条件即达成")
    void judge_anyMode_hitOne_achieved() {
        SchemeStandardVO standard = standard(1L, SatisfyModeEnum.ANY,
                cond(90), cond(100));

        StandardAchieveResult result = StandardAchieveJudge.judge(List.of(standard),
                Map.of("score", value("92", null, 1)));

        assertEquals(StandardAchieveEnum.ACHIEVED, result.achieves().get(1L));
    }

    @Test
    @DisplayName("空值不算达成，与汇算口径一致")
    void judge_hasValueZero_failed() {
        SchemeStandardVO standard = standard(1L, SatisfyModeEnum.ALL, cond(90));

        StandardAchieveResult result = StandardAchieveJudge.judge(List.of(standard),
                Map.of("score", value("90", null, 0)));

        assertEquals(AiResultEnum.FAILED, result.aiResult());
    }

    @Test
    @DisplayName("文本条件按文本阈值比较")
    void judge_textCondition_matchesText() {
        SchemeStandardCondVO cond = new SchemeStandardCondVO();
        cond.setMetricCode("result");
        cond.setOperator(CompareOperatorEnum.TEXT_EQ);
        cond.setThresholdText("通过");
        SchemeStandardVO standard = standard(1L, SatisfyModeEnum.ALL, cond);

        StandardAchieveResult result = StandardAchieveJudge.judge(List.of(standard),
                Map.of("result", value(null, "通过", 1)));

        assertEquals(AiResultEnum.PASSED, result.aiResult());
    }

    /**
     * 构造标准
     *
     * @param id     标准id
     * @param mode   满足方式
     * @param conds  条件
     * @return 标准
     */
    private SchemeStandardVO standard(Long id, SatisfyModeEnum mode, SchemeStandardCondVO... conds) {
        SchemeStandardVO standard = new SchemeStandardVO();
        standard.setId(id);
        standard.setSatisfyMode(mode);
        standard.setConds(List.of(conds));
        return standard;
    }

    private SchemeStandardCondVO cond(int threshold) {
        SchemeStandardCondVO cond = new SchemeStandardCondVO();
        cond.setMetricCode("score");
        cond.setOperator(CompareOperatorEnum.GE);
        cond.setThresholdNum(BigDecimal.valueOf(threshold));
        return cond;
    }

    private EmpMetricValue value(String num, String text, int hasValue) {
        EmpMetricValue value = new EmpMetricValue();
        value.setNumValue(num == null ? null : new BigDecimal(num));
        value.setTextValue(text);
        value.setHasValue(hasValue);
        return value;
    }
}
