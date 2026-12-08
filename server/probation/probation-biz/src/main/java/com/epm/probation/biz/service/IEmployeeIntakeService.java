package com.epm.probation.biz.service;

import com.epm.probation.api.dto.IntakeResult;
import com.epm.probation.api.dto.open.EmployeePushDTO;

/**
 * 任职推送建档服务
 *
 * <p>按需求 3.3 的顺序处理：查在册 → 命中更新 / 未命中判条件 → 状态判断。
 * 整个方法一个事务，避免「字段已更新但状态没流转」的中间态。
 */
public interface IEmployeeIntakeService {

    /**
     * 处理一条任职推送
     *
     * @param dto 推送报文
     * @return 处理结果；按规则不建档时返回忽略结果而不是抛异常
     */
    IntakeResult handle(EmployeePushDTO dto);
}
