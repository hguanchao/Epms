package com.epm.probation.api.dto;

import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.StandardAchieveEnum;

import java.util.Map;

/**
 * 转正标准达成判定结果
 *
 * @param achieves  每条标准的达成状态，键为标准版本行 id
 * @param aiResult  据此得出的 AI 评估结果
 * @param reason    判定说明，供日志与人工核查
 */
public record StandardAchieveResult(Map<Long, StandardAchieveEnum> achieves,
                                    AiResultEnum aiResult,
                                    String reason) {

    /**
     * 无标准：不涉及
     *
     * @return 判定结果
     */
    public static StandardAchieveResult notRequired() {
        return new StandardAchieveResult(Map.of(), AiResultEnum.NOT_REQUIRED, "方案未设转正标准");
    }

    /**
     * 有标准：按达成状态给结论
     *
     * @param achieves 达成状态
     * @return 判定结果
     */
    public static StandardAchieveResult of(Map<Long, StandardAchieveEnum> achieves) {
        boolean allAchieved = achieves.values().stream().allMatch(StandardAchieveEnum.ACHIEVED::equals);
        return new StandardAchieveResult(achieves,
                allAchieved ? AiResultEnum.PASSED : AiResultEnum.FAILED,
                allAchieved ? "全部转正标准已达成" : "存在未达成或待判定的转正标准");
    }
}
