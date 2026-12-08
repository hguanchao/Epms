package com.epm.probation.biz.domain;

import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.LaunchCheck;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.FlowStatusEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * 转正发起前置条件校验【设计 4.6.1、4.6.5】
 *
 * <p>条件：{@code scheme_id} 非空、流程状态 ∈ {待发起, 发起失败}、试用中、时间到。
 * 自动发起额外做两道重复防护：已有单据编码、当日已发起过（QD-17）。
 * 人工「重新发起」不受重复防护限制，但仍需通过前四条——否则会把已审批的单据再发起一次。
 */
public final class LaunchEligibilityChecker {

    private LaunchEligibilityChecker() {
    }

    /**
     * 校验发起前置条件
     *
     * @param employee 员工档案
     * @param today    业务日期（定时任务传调度日，手动传当天）
     * @param manual   是否人工发起；true 时跳过单据与当日发起的重复防护
     * @return 校验结果
     */
    public static LaunchCheck check(Employee employee, LocalDate today, boolean manual) {
        if (employee == null) {
            return LaunchCheck.reject("员工档案不存在");
        }
        if (employee.getSchemeId() == null) {
            return LaunchCheck.reject("尚未匹配转正方案");
        }
        Integer flowStatus = employee.getFlowStatus();
        if (!ObjUtil.equals(flowStatus, FlowStatusEnum.PENDING_LAUNCH.getCode())
                && !ObjUtil.equals(flowStatus, FlowStatusEnum.LAUNCH_FAILED.getCode())) {
            return LaunchCheck.reject("流程状态不是待发起或发起失败，不能发起");
        }
        if (!ObjUtil.equals(employee.getProbationStatus(), ProbationStatusEnum.PROBATION.getCode())) {
            return LaunchCheck.reject("员工已不是试用中状态");
        }
        if (employee.getApplyDate() == null) {
            return LaunchCheck.reject("转正申请日期为空，无法判断是否到期");
        }
        if (employee.getApplyDate().isAfter(today)) {
            return LaunchCheck.skipping();
        }
        if (manual) {
            return LaunchCheck.allow();
        }
        // 重复发起防护：已有单据编码说明基座那头已经有单，交给回传或人工处理
        if (StrUtil.isNotBlank(employee.getBillCode())) {
            return LaunchCheck.skipping();
        }
        LocalDateTime launchTime = employee.getLaunchTime() == null
                ? null : toLocalDateTime(employee.getLaunchTime());
        if (launchTime != null && !launchTime.toLocalDate().isBefore(today)) {
            return LaunchCheck.skipping();
        }
        return LaunchCheck.allow();
    }

    /**
     * Date 转 LocalDateTime
     *
     * @param date 日期
     * @return 本地日期时间
     */
    private static LocalDateTime toLocalDateTime(Date date) {
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
    }
}
