package com.epm.probation.biz.domain;

import com.epm.common.core.utils.DateUtil;
import com.epm.probation.api.dto.LaunchCheck;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.FlowStatusEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 转正发起前置校验单测
 */
class LaunchEligibilityCheckerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 22);

    @Test
    @DisplayName("全部条件满足时允许发起")
    void check_allPassed_allows() {
        Employee employee = employee(FlowStatusEnum.PENDING_LAUNCH, TODAY.minusDays(1));

        assertTrue(LaunchEligibilityChecker.check(employee, TODAY, false).allowed());
    }

    @Test
    @DisplayName("未到申请日期时跳过而不是失败")
    void check_beforeApplyDate_skips() {
        Employee employee = employee(FlowStatusEnum.PENDING_LAUNCH, TODAY.plusDays(1));

        LaunchCheck check = LaunchEligibilityChecker.check(employee, TODAY, false);

        assertTrue(check.skip());
        assertFalse(check.allowed());
    }

    @Test
    @DisplayName("方案未匹配时阻断")
    void check_noScheme_rejects() {
        Employee employee = employee(FlowStatusEnum.PENDING_LAUNCH, TODAY.minusDays(1));
        employee.setSchemeId(null);

        LaunchCheck check = LaunchEligibilityChecker.check(employee, TODAY, false);

        assertNotNull(check.message());
    }

    @Test
    @DisplayName("已进入审批状态时阻断，避免重复发起")
    void check_approving_rejects() {
        Employee employee = employee(FlowStatusEnum.APPROVING, TODAY.minusDays(1));

        assertNotNull(LaunchEligibilityChecker.check(employee, TODAY, false).message());
    }

    @Test
    @DisplayName("非试用中时阻断")
    void check_notProbation_rejects() {
        Employee employee = employee(FlowStatusEnum.PENDING_LAUNCH, TODAY.minusDays(1));
        employee.setProbationStatus(ProbationStatusEnum.PASSED.getCode());

        assertNotNull(LaunchEligibilityChecker.check(employee, TODAY, false).message());
    }

    @Test
    @DisplayName("已有单据编码时自动发起跳过")
    void check_hasBillCode_skips() {
        Employee employee = employee(FlowStatusEnum.PENDING_LAUNCH, TODAY.minusDays(1));
        employee.setBillCode("ZZ2026001");

        assertTrue(LaunchEligibilityChecker.check(employee, TODAY, false).skip());
    }

    @Test
    @DisplayName("当日已发起过时跳过")
    void check_launchedToday_skips() {
        Employee employee = employee(FlowStatusEnum.PENDING_LAUNCH, TODAY.minusDays(1));
        employee.setLaunchTime(DateUtil.now());

        assertTrue(LaunchEligibilityChecker.check(employee, TODAY, false).skip());
    }

    @Test
    @DisplayName("人工重新发起不受单据与当日发起限制")
    void check_manual_ignoresDuplicateGuard() {
        Employee employee = employee(FlowStatusEnum.PENDING_LAUNCH, TODAY.minusDays(1));
        employee.setBillCode("ZZ2026001");
        employee.setLaunchTime(DateUtil.now());

        assertTrue(LaunchEligibilityChecker.check(employee, TODAY, true).allowed());
    }

    /**
     * 构造可发起的员工
     *
     * @param flowStatus 流程状态
     * @param applyDate  申请日期
     * @return 员工
     */
    private Employee employee(FlowStatusEnum flowStatus, LocalDate applyDate) {
        Employee employee = new Employee();
        employee.setSchemeId(1001L);
        employee.setFlowStatus(flowStatus.getCode());
        employee.setProbationStatus(ProbationStatusEnum.PROBATION.getCode());
        employee.setApplyDate(applyDate);
        return employee;
    }
}
