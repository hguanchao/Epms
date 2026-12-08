package com.epm.probation.biz.domain;

import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.FlowStatusEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.epm.probation.api.vo.SchemeNodeTimeVO;
import com.epm.probation.api.vo.SchemeVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 延期转正日期与前置条件测试
 *
 * <p>核心断言：只有实习生方案可延期、新日期不能早于今天、校验日算法与方案匹配一致。
 */
class PostponeDateCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 22);

    private static final LocalDate NEW_DATE = LocalDate.of(2026, 12, 1);

    @Test
    @DisplayName("实习生方案待发起且新日期不早于今天时允许延期")
    void eligibility_intern_allowed() {
        assertTrue(PostponeDateCalculator.eligibility(employee(), scheme(), NEW_DATE, TODAY).allowed());
    }

    @Test
    @DisplayName("试用期转正方案不允许延期")
    void eligibility_probationScheme_rejected() {
        SchemeVO scheme = scheme();
        scheme.setSchemeType(SchemeTypeEnum.PROBATION);

        AdminCheck result = PostponeDateCalculator.eligibility(employee(), scheme, NEW_DATE, TODAY);

        assertFalse(result.allowed());
        assertEquals("仅实习生通过考核期方案可延期", result.reason());
    }

    @Test
    @DisplayName("新日期早于今天时拒绝")
    void eligibility_historyDate_rejected() {
        AdminCheck result = PostponeDateCalculator.eligibility(
                employee(), scheme(), TODAY.minusDays(1), TODAY);

        assertFalse(result.allowed());
        assertEquals("预计转正时间不能早于今天", result.reason());
    }

    @Test
    @DisplayName("非试用中员工不允许延期")
    void eligibility_notProbation_rejected() {
        Employee employee = employee();
        employee.setProbationStatus(ProbationStatusEnum.PASSED.getCode());

        assertFalse(PostponeDateCalculator.eligibility(employee, scheme(), NEW_DATE, TODAY).allowed());
    }

    @Test
    @DisplayName("已进入审批的单据不允许延期")
    void eligibility_approving_rejected() {
        Employee employee = employee();
        employee.setFlowStatus(FlowStatusEnum.APPROVING.getCode());

        assertFalse(PostponeDateCalculator.eligibility(employee, scheme(), NEW_DATE, TODAY).allowed());
    }

    @Test
    @DisplayName("有评估事项时校验日取结果确认截止日前3天")
    void verifyDate_withAssessment_resultConfirmBased() {
        SchemeVO scheme = scheme();
        scheme.setNodeTimes(List.of(nodeTime(NodeTypeEnum.RESULT_CONFIRM, 2, 10, 7)));

        LocalDate result = PostponeDateCalculator.verifyDate(
                employee(), scheme, NEW_DATE, NEW_DATE.minusDays(10), true);

        assertEquals(LocalDate.of(2026, 11, 21), result);
    }

    @Test
    @DisplayName("未设评估事项时校验日取申请日前3天")
    void verifyDate_withoutAssessment_applyBased() {
        LocalDate result = PostponeDateCalculator.verifyDate(
                employee(), scheme(), NEW_DATE, NEW_DATE.minusDays(10), false);

        assertEquals(LocalDate.of(2026, 11, 18), result);
    }

    @Test
    @DisplayName("以入职日为基准的环节不随延期改变")
    void nodeWindow_entryBased_unchanged() {
        PostponeDateCalculator.Window window = PostponeDateCalculator.nodeWindow(
                employee(), nodeTime(NodeTypeEnum.TARGET_CONFIRM, 1, 5, 10), NEW_DATE);

        assertEquals(LocalDate.of(2026, 10, 7), window.startDate());
        assertEquals(LocalDate.of(2026, 10, 12), window.endDate());
    }

    @Test
    @DisplayName("以转正日为基准的环节随延期重算")
    void nodeWindow_regularDateBased_shifted() {
        PostponeDateCalculator.Window window = PostponeDateCalculator.nodeWindow(
                employee(), nodeTime(NodeTypeEnum.RESULT_CONFIRM, 2, 10, 7), NEW_DATE);

        assertEquals(LocalDate.of(2026, 11, 21), window.startDate());
        assertEquals(LocalDate.of(2026, 11, 24), window.endDate());
        assertNull(PostponeDateCalculator.nodeWindow(employee(), null, NEW_DATE));
    }

    private Employee employee() {
        Employee employee = new Employee();
        employee.setProbationStatus(ProbationStatusEnum.PROBATION.getCode());
        employee.setFlowStatus(FlowStatusEnum.PENDING_LAUNCH.getCode());
        employee.setSchemeId(10L);
        employee.setStartDate(LocalDate.of(2026, 10, 2));
        return employee;
    }

    private SchemeVO scheme() {
        SchemeVO scheme = new SchemeVO();
        scheme.setId(10L);
        scheme.setSchemeType(SchemeTypeEnum.INTERN);
        scheme.setApplyDays(10);
        scheme.setAssessEnabled(1);
        return scheme;
    }

    private SchemeNodeTimeVO nodeTime(NodeTypeEnum type, int offsetBase, int start, int end) {
        SchemeNodeTimeVO time = new SchemeNodeTimeVO();
        time.setNodeType(type);
        time.setOffsetBase(offsetBase);
        time.setStartOffset(start);
        time.setEndOffset(end);
        return time;
    }
}
