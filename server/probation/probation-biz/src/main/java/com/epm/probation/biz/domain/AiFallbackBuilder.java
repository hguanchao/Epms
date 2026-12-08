package com.epm.probation.biz.domain;

import com.epm.probation.api.dto.AssessmentCalculation;
import com.epm.probation.api.dto.ai.AiSummaryPayload;
import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.MetricTypeEnum;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 总结规则兜底模板【设计 4.9.3】
 *
 * <p>固定三段，不调模型、不做计算、不加分、不标记来源：
 * ① 综合评价（姓名/部门/岗位、评估得分、AI 评估结果）；
 * ② 试用期评估详情（逐项「名称：得分」）；
 * ③ 额外扣分（仅减分项命中且扣分 > 0 时输出）。
 *
 * <p>兜底本身也要能容忍残缺数据：本地数据读取失败时各段自动退化为省略，
 * 但综合评价始终保留——空内容比少一段更糟。
 */
public final class AiFallbackBuilder {

    private AiFallbackBuilder() {
    }

    /**
     * 生成兜底文案
     *
     * @param payload      摘要数据，读取失败时传 null
     * @param calculation  汇算结果，可空
     * @param aiResult     AI 评估结果，可空
     * @return 兜底文案
     */
    public static String build(AiSummaryPayload payload,
                               AssessmentCalculation calculation,
                               AiResultEnum aiResult) {
        List<String> lines = new ArrayList<>();
        lines.add(firstSection(payload, calculation, aiResult));
        lines.add(secondSection(payload));
        appendDeduction(lines, payload, calculation);
        return String.join("\n", lines);
    }

    /**
     * 第一段：综合评价
     */
    private static String firstSection(AiSummaryPayload payload,
                                       AssessmentCalculation calculation,
                                       AiResultEnum aiResult) {
        StringBuilder sb = new StringBuilder("综合评价：");
        if (payload != null && payload.getEmployeeInfo() != null) {
            AiSummaryPayload.EmployeeInfo info = payload.getEmployeeInfo();
            append(sb, info.getName());
            append(sb, info.getDeptName());
            append(sb, info.getPosition());
        }
        if (calculation != null) {
            append(sb, "评估得分 " + calculation.getFinalScore().toPlainString());
        }
        if (aiResult != null) {
            append(sb, "AI 评估结果" + aiResult.getDesc());
        }
        return sb.toString();
    }

    /**
     * 第二段：试用期评估详情
     */
    private static String secondSection(AiSummaryPayload payload) {
        StringBuilder sb = new StringBuilder("试用期评估详情：");
        if (payload != null && payload.getEvaluation() != null
                && payload.getEvaluation().getItems() != null) {
            for (AiSummaryPayload.Item item : payload.getEvaluation().getItems()) {
                if (item == null || item.getName() == null) {
                    continue;
                }
                sb.append(item.getName()).append("：")
                        .append(item.getScore() == null ? "—" : item.getScore()).append("；");
            }
        }
        return sb.toString();
    }

    /**
     * 第三段：额外扣分（仅减分项命中且扣分 > 0）
     */
    private static void appendDeduction(List<String> lines,
                                        AiSummaryPayload payload,
                                        AssessmentCalculation calculation) {
        if (calculation == null || calculation.getDeductScore() == null
                || calculation.getDeductScore().compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        if (payload == null || payload.getEvaluation() == null
                || payload.getEvaluation().getItems() == null) {
            return;
        }
        List<String> deducted = new ArrayList<>();
        for (AiSummaryPayload.Item item : payload.getEvaluation().getItems()) {
            if (item != null && MetricTypeEnum.DEDUCTION.name().equals(item.getType())) {
                deducted.add(item.getName());
            }
        }
        if (!deducted.isEmpty()) {
            lines.add("额外扣分：" + String.join("、", deducted));
        }
    }

    /**
     * 非空则追加，用顿号分隔
     */
    private static void append(StringBuilder sb, String text) {
        if (text != null && !text.isBlank()) {
            if (sb.length() > "综合评价：".length()) {
                sb.append("、");
            }
            sb.append(text);
        }
    }
}
