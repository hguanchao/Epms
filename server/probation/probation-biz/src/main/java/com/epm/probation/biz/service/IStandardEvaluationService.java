package com.epm.probation.biz.service;

import com.epm.probation.api.dto.StandardAchieveResult;

/**
 * 转正标准状态与 AI 评估结果服务
 *
 * <p>03:00 定时判定与发起前实时重算共用同一条路径，保证两处结论一致。
 */
public interface IStandardEvaluationService {

    /**
     * 判定并落库
     *
     * @param dataId 数据ID
     * @return 判定结果；员工或方案不存在时返回 null
     */
    StandardAchieveResult evaluate(String dataId);
}
