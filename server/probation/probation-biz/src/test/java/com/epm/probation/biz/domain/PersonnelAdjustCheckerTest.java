package com.epm.probation.biz.domain;

import com.epm.probation.api.entity.EmpNode;
import com.epm.probation.api.entity.Staff;
import com.epm.probation.api.enums.NodeStatusEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 人员调整判定测试
 */
class PersonnelAdjustCheckerTest {

    @Test
    @DisplayName("进行中与非终态环节可改派")
    void nodeEditable_nonFinal_allowed() {
        assertTrue(PersonnelAdjustChecker.nodeEditable(node(NodeStatusEnum.PENDING)).allowed());
        assertTrue(PersonnelAdjustChecker.nodeEditable(node(NodeStatusEnum.IN_PROGRESS)).allowed());
        assertTrue(PersonnelAdjustChecker.nodeEditable(node(NodeStatusEnum.OVERDUE)).allowed());
    }

    @Test
    @DisplayName("已完成与已终止环节不可改派")
    void nodeEditable_final_rejected() {
        assertFalse(PersonnelAdjustChecker.nodeEditable(node(NodeStatusEnum.COMPLETED)).allowed());
        assertFalse(PersonnelAdjustChecker.nodeEditable(node(NodeStatusEnum.TERMINATED)).allowed());
    }

    @Test
    @DisplayName("环节不存在时不可改派")
    void nodeEditable_null_rejected() {
        assertFalse(PersonnelAdjustChecker.nodeEditable(null).allowed());
    }

    @Test
    @DisplayName("超管可见全部在职候选人")
    void candidateVisible_super_allAllowed() {
        assertTrue(PersonnelAdjustChecker.candidateVisible(staff("1", "D1"), null));
    }

    @Test
    @DisplayName("部门在可见范围内时可作候选")
    void candidateVisible_inScope_allowed() {
        assertTrue(PersonnelAdjustChecker.candidateVisible(staff("1", "D2"), List.of("D1", "D2")));
    }

    @Test
    @DisplayName("离职或范围外员工不可作候选")
    void candidateVisible_outOfScope_rejected() {
        assertFalse(PersonnelAdjustChecker.candidateVisible(staff("1", "D1"), List.of("D2")));
        assertFalse(PersonnelAdjustChecker.candidateVisible(staff("0", "D1"), null));
        assertFalse(PersonnelAdjustChecker.candidateVisible(staff("1", "D1"), List.of()));
        assertFalse(PersonnelAdjustChecker.candidateVisible(null, null));
    }

    private EmpNode node(NodeStatusEnum status) {
        EmpNode node = new EmpNode();
        node.setStatus(status.getCode());
        return node;
    }

    private Staff staff(String status, String deptId) {
        Staff staff = new Staff();
        staff.setStatus(Integer.valueOf(status));
        staff.setDeptId(deptId);
        return staff;
    }
}
