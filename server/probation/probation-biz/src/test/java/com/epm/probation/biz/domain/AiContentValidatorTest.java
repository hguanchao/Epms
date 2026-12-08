package com.epm.probation.biz.domain;

import com.epm.probation.api.dto.ai.AiSummaryContent;
import com.epm.probation.api.enums.AiResultEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * AI 输出内容校验单测
 */
class AiContentValidatorTest {

    @Test
    @DisplayName("合法内容通过校验")
    void validate_validContent_passes() {
        assertNull(AiContentValidator.validate(valid(), AiResultEnum.PASSED));
    }

    @Test
    @DisplayName("综合评价超过55字被拒绝")
    void validate_longOverall_rejects() {
        AiSummaryContent content = valid();
        content.setOverallComment("x".repeat(56));

        assertNotNull(AiContentValidator.validate(content, AiResultEnum.PASSED));
    }

    @Test
    @DisplayName("关键数据摘要超过4项被拒绝")
    void validate_tooManyMetrics_rejects() {
        AiSummaryContent content = valid();
        content.setKeyMetricSummary(List.of("a", "b", "c", "d", "e"));

        assertNotNull(AiContentValidator.validate(content, AiResultEnum.PASSED));
    }

    @Test
    @DisplayName("优势条数为1被拒绝")
    void validate_oneStrength_rejects() {
        AiSummaryContent content = valid();
        content.setStrengths(List.of("a"));

        assertNotNull(AiContentValidator.validate(content, AiResultEnum.PASSED));
    }

    @Test
    @DisplayName("总字数超出区间被拒绝")
    void validate_outOfRangeLength_rejects() {
        AiSummaryContent content = valid();
        content.setStrengths(List.of("x".repeat(200), "y".repeat(200)));

        assertNotNull(AiContentValidator.validate(content, AiResultEnum.PASSED));
    }

    @Test
    @DisplayName("标准全达成但结论不通过被拒绝")
    void validate_contradictoryConclusion_rejects() {
        AiSummaryContent content = valid();
        content.setConclusion("不通过");

        assertNotNull(AiContentValidator.validate(content, AiResultEnum.PASSED));
    }

    @Test
    @DisplayName("模型输出为空被拒绝")
    void validate_nullContent_rejects() {
        assertNotNull(AiContentValidator.validate(null, AiResultEnum.PASSED));
    }

    /**
     * 构造合法内容：总字数控制在 250~350
     */
    private AiSummaryContent valid() {
        AiSummaryContent content = new AiSummaryContent();
        content.setOverallComment("张三在琶洲店试用期表现稳定，业绩达成较好，团队协作积极，整体符合转正要求，建议通过。");
        content.setKeyMetricSummary(List.of("业绩 92 分", "参才认证通过", "培训完成率 100%"));
        content.setStrengths(List.of(
                "业绩持续高于目标，月度达成率稳定在 90% 以上，客户反馈正向，具备独立处理门店日常事务的能力，并在多次关键任务中承担主导角色，结果可量化且可复盘。",
                "团队协作意识强，主动分享经验并协助新同事熟悉流程，在跨部门沟通中表现出良好的协调与推进能力。"));
        content.setImprovements(List.of(
                "在高峰时段的现场统筹仍有提升空间，建议进一步加强排班预判与突发情况的应变能力，并提前做好人员与物料的冗余准备以降低波动影响。",
                "对数据的复盘深度可以加强，建议养成定期汇总关键指标并提炼改进动作的习惯。"));
        content.setConclusion("通过");
        return content;
    }
}
