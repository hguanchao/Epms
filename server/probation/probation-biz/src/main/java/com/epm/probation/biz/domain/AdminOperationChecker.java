package com.epm.probation.biz.domain;

import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.FlowStatusEnum;

/**
 * 管理端写操作的通用显示条件
 *
 * <p>数据调整、人员调整、方案调整都只在「待发起/发起失败 + 已匹配方案」时开放。
 * 口径收敛在这里，避免各操作各写一套、漏掉某个状态【需求 6.1、6.2】。
 */
public final class AdminOperationChecker {

    private AdminOperationChecker() {
    }

    /**
     * 判定员工是否处于可调整状态
     *
     * @param employee 员工主档，可为 null
     * @return 判定结果
     */
    public static AdminCheck check(Employee employee) {
        if (employee == null) {
            return AdminCheck.reject("员工不存在");
        }
        FlowStatusEnum flow = FlowStatusEnum.of(employee.getFlowStatus());
        if (flow != FlowStatusEnum.PENDING_LAUNCH && flow != FlowStatusEnum.LAUNCH_FAILED) {
            return AdminCheck.reject("仅待发起或发起失败状态可调整");
        }
        if (employee.getSchemeId() == null) {
            return AdminCheck.reject("尚未匹配试用期方案");
        }
        return AdminCheck.allow();
    }
}
