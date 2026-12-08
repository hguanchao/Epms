package com.epm.probation.biz.domain;

import com.epm.probation.api.dto.AssessmentCalculation;
import com.epm.probation.api.dto.ai.AiSummaryPayload;
import com.epm.probation.api.enums.AiResultEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI 规则兜底模板单测
 */
class AiFallbackBuilderTest {

    @Test
    @DisplayName("完整数据生成三段内容")
    void build_fullData_threeSections() {
        String text = AiFallbackBuilder.build(payload(), calculation("10.00"), AiResultEnum.PASSED);

        assertTrue(text.contains("综合评价"));
        assertTrue(text.contains("张三"));
        assertTrue(text.contains("评估得分 92.00"));
        assertTrue(text.contains("试用期评估详情"));
        assertTrue(text.contains("业绩得分：85"));
    }

    @Test
    @DisplayName("有减分项与扣分才输出第三段")
    void build_deduction_outputsThirdSection() {
        AiSummaryPayload payload = payload();
        AiSummaryPayload.Item deduction = new AiSummaryPayload.Item();
        deduction.setType("DEDUCTION");
        deduction.setName("客诉扣分");
        payload.getEvaluation().getItems().add(deduction);

        String text = AiFallbackBuilder.build(payload, calculation("3.00"), AiResultEnum.FAILED);

        assertTrue(text.contains("额外扣分"));
        assertTrue(text.contains("客诉扣分"));
    }

    @Test
    @DisplayName("扣分为0时不输出第三段")
    void build_zeroDeduction_noThirdSection() {
        AiSummaryPayload payload = payload();
        AiSummaryPayload.Item deduction = new AiSummaryPayload.Item();
        deduction.setType("DEDUCTION");
        deduction.setName("客诉扣分");
        payload.getEvaluation().getItems().add(deduction);

        String text = AiFallbackBuilder.build(payload, calculation("0.00"), AiResultEnum.PASSED);

        assertFalse(text.contains("额外扣分"));
    }

    @Test
    @DisplayName("本地数据读取失败时仍输出综合评价")
    void build_nullPayload_stillHasFirstSection() {
        String text = AiFallbackBuilder.build(null, null, AiResultEnum.PASSED);

        assertTrue(text.contains("综合评价"));
        assertTrue(text.contains("通过"));
    }

    private AiSummaryPayload payload() {
        AiSummaryPayload payload = new AiSummaryPayload();
        AiSummaryPayload.EmployeeInfo info = new AiSummaryPayload.EmployeeInfo();
        info.setName("张三");
        info.setDeptName("琶洲店");
        info.setPosition("店员");
        payload.setEmployeeInfo(info);
        AiSummaryPayload.Evaluation evaluation = new AiSummaryPayload.Evaluation();
        AiSummaryPayload.Item item = new AiSummaryPayload.Item();
        item.setName("业绩得分");
        item.setScore("85");
        evaluation.setItems(new java.util.ArrayList<>(List.of(item)));
        payload.setEvaluation(evaluation);
        return payload;
    }

    private AssessmentCalculation calculation(String deduct) {
        AssessmentCalculation calculation = new AssessmentCalculation();
        calculation.setFinalScore(new BigDecimal("92.00"));
        calculation.setDeductScore(new BigDecimal(deduct));
        return calculation;
    }
}
