package com.epm.probation.biz.domain;

import com.epm.probation.api.entity.Org;
import com.epm.probation.api.enums.ProbationStatusEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 任职推送判定规则测试
 *
 * <p>三个规则都直接决定「建不建档、判不判通过」，错一个就是成批数据错，所以边界要逐条钉住。
 */
class IntakeDeciderTest {

    @Test
    @DisplayName("条件A：门店 + 合同工 + 试用期员工，纳入")
    void shouldIntake_conditionA_contract() {
        assertTrue(IntakeDecider.shouldIntake("门店", "合同工", "试用期员工"));
    }

    @Test
    @DisplayName("条件A：机动小组 + 实习人员 + 考核期实习生，纳入")
    void shouldIntake_conditionA_intern() {
        assertTrue(IntakeDecider.shouldIntake("机动小组", "实习人员", "考核期实习生"));
    }

    @Test
    @DisplayName("条件A：门店 + 实习人员 + 试用期员工，也纳入（用工类型组内是或）")
    void shouldIntake_conditionA_mixedTypes() {
        assertTrue(IntakeDecider.shouldIntake("门店", "实习人员", "试用期员工"));
    }

    @Test
    @DisplayName("条件B：非门店 + 合同工 + 试用期员工，纳入")
    void shouldIntake_conditionB() {
        assertTrue(IntakeDecider.shouldIntake("片区", "合同工", "试用期员工"));
    }

    @Test
    @DisplayName("条件B不认实习生：非门店 + 实习人员 + 考核期实习生，不纳入")
    void shouldIntake_conditionB_rejectsIntern() {
        assertFalse(IntakeDecider.shouldIntake("片区", "实习人员", "考核期实习生"));
    }

    @Test
    @DisplayName("部门类别为空时两个条件都不成立，不纳入")
    void shouldIntake_blankCategory_rejected() {
        assertFalse(IntakeDecider.shouldIntake(null, "合同工", "试用期员工"));
    }

    @Test
    @DisplayName("岗位状态已转正时不纳入")
    void shouldIntake_passedPost_rejected() {
        assertFalse(IntakeDecider.shouldIntake("门店", "合同工", "正式员工"));
    }

    @Test
    @DisplayName("转正后离职判已通过（状态判断第一优先级）")
    void decideStatus_regularThenLeave_passed() {
        assertEquals(ProbationStatusEnum.PASSED, IntakeDecider.decideStatus("正式员工", "离职"));
    }

    @Test
    @DisplayName("已过考核期实习生同样判已通过")
    void decideStatus_internPassed_passed() {
        assertEquals(ProbationStatusEnum.PASSED, IntakeDecider.decideStatus("已过考核期实习生", null));
    }

    @Test
    @DisplayName("未转正且离职判未通过")
    void decideStatus_leaveOnly_failed() {
        assertEquals(ProbationStatusEnum.FAILED, IntakeDecider.decideStatus("试用期员工", "离职"));
    }

    @Test
    @DisplayName("普通变更保持试用中")
    void decideStatus_normalChange_probation() {
        assertEquals(ProbationStatusEnum.PROBATION, IntakeDecider.decideStatus("试用期员工", "调动"));
    }

    @Test
    @DisplayName("HRBP 取路径上最近一个已配置的部门")
    void pickHrbp_nearestConfigured_returnsIt() {
        List<Org> orgs = List.of(org("1", null), org("12", "H01"), org("1203", null));

        Org hit = IntakeDecider.pickHrbp("/1/12/1203/", orgs);

        assertEquals("12", hit.getDeptId());
    }

    @Test
    @DisplayName("部门自己配了 HRBP 时优先用自己")
    void pickHrbp_selfConfigured_returnsSelf() {
        List<Org> orgs = List.of(org("1", "H00"), org("1203", "H03"));

        Org hit = IntakeDecider.pickHrbp("/1/1203/", orgs);

        assertEquals("1203", hit.getDeptId());
    }

    @Test
    @DisplayName("路径上都没有 HRBP 时返回空")
    void pickHrbp_noneConfigured_returnsNull() {
        assertNull(IntakeDecider.pickHrbp("/1/12/", List.of(org("1", null), org("12", null))));
    }

    @Test
    @DisplayName("部门列表为空时返回空，不抛异常")
    void pickHrbp_emptyOrgs_returnsNull() {
        assertNull(IntakeDecider.pickHrbp("/1/12/", List.of()));
        assertNull(IntakeDecider.pickHrbp(null, List.of(org("1", "H01"))));
    }

    @Test
    @DisplayName("部门路径解析出根到自身的全部部门ID")
    void pathDeptIds_returnsAllSegments() {
        assertEquals(List.of("1", "12", "1203"), IntakeDecider.pathDeptIds("/1/12/1203/"));
    }

    /**
     * 构造组织
     *
     * @param deptId 部门ID
     * @param hrbpId HRBP ID，null 表示未配置
     * @return 组织
     */
    private Org org(String deptId, String hrbpId) {
        Org org = new Org();
        org.setDeptId(deptId);
        org.setHrbpId(hrbpId);
        org.setHrbpName(hrbpId == null ? null : "HRBP-" + hrbpId);
        return org;
    }
}
