package com.epm.probation.biz.domain;

import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.ai.AiSummaryContent;
import com.epm.probation.api.enums.AiResultEnum;

import java.util.List;

/**
 * AI 输出校验【设计 4.9.2】
 *
 * <p>业务校验放在框架之外，不依赖 Spring AI 的 BeanOutputConverter——
 * 将来换模型/换框架时规则不变。校验失败归 {@code INVALID_CONTENT} 并走规则兜底，
 * 不重试、不抛异常【5.4(4)】。
 */
public final class AiContentValidator {

    /**
     * 综合评价上限字数
     */
    private static final int MAX_OVERALL_LENGTH = 55;

    /**
     * 关键数据摘要上限条数
     */
    private static final int MAX_KEY_METRIC_COUNT = 4;

    /**
     * 总字数区间
     */
    private static final int MIN_TOTAL_LENGTH = 250;
    private static final int MAX_TOTAL_LENGTH = 350;

    private AiContentValidator() {
    }

    /**
     * 校验模型输出
     *
     * @param content  模型输出；null 视为非法
     * @param aiResult AI 评估结果，用于结论一致性判定
     * @return 首个错误原因；校验通过返回 null
     */
    public static String validate(AiSummaryContent content, AiResultEnum aiResult) {
        if (content == null) {
            return "模型输出为空";
        }
        if (StrUtil.isBlank(content.getOverallComment())) {
            return "缺少综合评价";
        }
        if (content.getOverallComment().length() > MAX_OVERALL_LENGTH) {
            return "综合评价超过 55 字";
        }
        if (CollUtil.isEmpty(content.getKeyMetricSummary())) {
            return "缺少关键数据摘要";
        }
        if (content.getKeyMetricSummary().size() > MAX_KEY_METRIC_COUNT) {
            return "关键数据摘要超过 4 项";
        }
        String listError = validateList("优势表现", content.getStrengths());
        if (listError != null) {
            return listError;
        }
        listError = validateList("待改进项", content.getImprovements());
        if (listError != null) {
            return listError;
        }
        int total = totalLength(content);
        if (total < MIN_TOTAL_LENGTH || total > MAX_TOTAL_LENGTH) {
            return "总字数不在 250~350 区间，实际 " + total;
        }
        return validateConclusion(content.getConclusion(), aiResult);
    }

    /**
     * 校验条数（2~3 条）
     */
    private static String validateList(String name, List<String> items) {
        if (CollUtil.isEmpty(items)) {
            return "缺少" + name;
        }
        if (items.size() < 2 || items.size() > 3) {
            return name + "条数不在 2~3 条";
        }
        return null;
    }

    /**
     * 结论与标准一致性
     *
     * <p>标准全部达成（通过）却写「不予转正」判为非法，反之亦然。
     * 不涉及/未评估不参与比对。
     */
    private static String validateConclusion(String conclusion, AiResultEnum aiResult) {
        if (aiResult != AiResultEnum.PASSED && aiResult != AiResultEnum.FAILED) {
            return null;
        }
        if (StrUtil.isBlank(conclusion)) {
            return "缺少结论";
        }
        boolean modelPassed = conclusion.contains("通过") && !conclusion.contains("不通过");
        boolean expectedPassed = aiResult == AiResultEnum.PASSED;
        return modelPassed == expectedPassed ? null : "结论与转正标准不一致：" + conclusion;
    }

    /**
     * 统计总字数（不含分隔符）
     */
    private static int totalLength(AiSummaryContent content) {
        int total = length(content.getOverallComment());
        total += lengths(content.getKeyMetricSummary());
        total += lengths(content.getStrengths());
        total += lengths(content.getImprovements());
        return total;
    }

    private static int lengths(List<String> items) {
        if (CollUtil.isEmpty(items)) {
            return 0;
        }
        return items.stream().mapToInt(AiContentValidator::length).sum();
    }

    private static int length(String text) {
        return text == null ? 0 : text.length();
    }
}
