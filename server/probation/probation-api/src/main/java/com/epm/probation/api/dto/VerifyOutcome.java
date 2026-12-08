package com.epm.probation.api.dto;

import com.epm.probation.api.enums.VerifyStatusEnum;

import java.util.List;

/**
 * 完整性校验结果
 *
 * @param metric              指标类校验结果；未设评估事项时为 null
 * @param standard            标准类校验结果
 * @param overall             合并后的员工级校验状态
 * @param missingMetricCodes  指标类缺失的数据编码
 * @param missingStandardCodes 标准类缺失的数据编码
 */
public record VerifyOutcome(VerifyStatusEnum metric, VerifyStatusEnum standard,
                            VerifyStatusEnum overall,
                            List<String> missingMetricCodes, List<String> missingStandardCodes) {

    /**
     * 发起前的阻断文案
     *
     * @return 可发起时返回 null；否则返回定向提示
     */
    public String blockMessage() {
        if (overall != VerifyStatusEnum.ABNORMAL) {
            return null;
        }
        StringBuilder text = new StringBuilder();
        if (metric == VerifyStatusEnum.ABNORMAL) {
            text.append("请先完善试用期评估考核数据");
        }
        if (standard == VerifyStatusEnum.ABNORMAL) {
            if (text.length() > 0) {
                text.append("；");
            }
            text.append("请先完善转正标准考核数据");
        }
        return text.toString();
    }
}
