package com.epm.probation.api.dto;

/**
 * 汇算补算候选
 *
 * <p>带环节主键是为了游标分页：只返回 {@code data_id} 就没有可比较的游标，
 * 只能改用 offset，而更新过的行会反复落在同一页形成死循环。
 *
 * @param id     结果确认环节主键，作为游标
 * @param dataId 数据ID
 */
public record ScoreCandidate(Long id, String dataId) {
}
