package com.epm.probation.biz.domain;

import com.epm.probation.api.entity.EmpNode;
import com.epm.probation.api.enums.NodeStatusEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 环节确认校验测试
 *
 * <p>顺序与优先级是重点：越权必须在读状态前被拒；已完成的重复点击返回成功；
 * 已终止不能再确认。这三条只要有一条松动，都会出现「不该确认的人确认了」。
 */
class NodeConfirmCheckerTest {

    private static final String OPERATOR = "E10086";

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 22);

    @Test
    @DisplayName("执行人本人且环节进行中时允许确认")
    void check_executorInProgress_allowed() {
        NodeConfirmCheck result = NodeConfirmChecker.check(node(NodeStatusEnum.IN_PROGRESS, "E10086",
                TODAY.minusDays(1)), OPERATOR, TODAY);

        assertTrue(result.allowed());
        assertFalse(result.idempotent());
    }

    @Test
    @DisplayName("已超期的环节仍可确认")
    void check_overdue_allowed() {
        assertTrue(NodeConfirmChecker.check(node(NodeStatusEnum.OVERDUE, OPERATOR, TODAY.minusDays(5)),
                OPERATOR, TODAY).allowed());
    }

    @Test
    @DisplayName("非执行人确认被拒，即使环节状态正常")
    void check_notExecutor_rejected() {
        NodeConfirmCheck result = NodeConfirmChecker.check(node(NodeStatusEnum.IN_PROGRESS, "E20000",
                TODAY.minusDays(1)), OPERATOR, TODAY);

        assertFalse(result.allowed());
        assertEquals("当前用户不是该环节执行人", result.message());
    }

    @Test
    @DisplayName("环节已终止时拒绝确认")
    void check_terminated_rejected() {
        NodeConfirmCheck result = NodeConfirmChecker.check(node(NodeStatusEnum.TERMINATED, OPERATOR,
                TODAY.minusDays(1)), OPERATOR, TODAY);

        assertEquals("环节已终止，无法确认", result.message());
    }

    @Test
    @DisplayName("待开始的环节不能确认")
    void check_pending_rejected() {
        NodeConfirmCheck result = NodeConfirmChecker.check(node(NodeStatusEnum.PENDING, OPERATOR,
                TODAY.plusDays(1)), OPERATOR, TODAY);

        assertEquals("环节尚未开始，不能确认", result.message());
    }

    @Test
    @DisplayName("已完成的重复点击按幂等成功处理")
    void check_completed_idempotent() {
        NodeConfirmCheck result = NodeConfirmChecker.check(node(NodeStatusEnum.COMPLETED, OPERATOR,
                TODAY.minusDays(2)), OPERATOR, TODAY);

        assertTrue(result.idempotent());
        assertFalse(result.allowed());
    }

    @Test
    @DisplayName("状态是进行中但当前时间早于开始日期时拒绝")
    void check_beforeStartDate_rejected() {
        NodeConfirmCheck result = NodeConfirmChecker.check(node(NodeStatusEnum.IN_PROGRESS, OPERATOR,
                TODAY.plusDays(1)), OPERATOR, TODAY);

        assertEquals("环节未到开始时间", result.message());
    }

    @Test
    @DisplayName("环节不存在时返回明确提示")
    void check_nullNode_rejected() {
        assertEquals("环节不存在", NodeConfirmChecker.check(null, OPERATOR, TODAY).message());
    }

    @Test
    @DisplayName("未解析出登录人身份时不允许确认")
    void check_blankOperator_rejected() {
        NodeConfirmCheck result = NodeConfirmChecker.check(node(NodeStatusEnum.IN_PROGRESS, OPERATOR,
                TODAY.minusDays(1)), "  ", TODAY);

        assertEquals("未获取到当前登录人的员工身份", result.message());
    }

    /**
     * 构造环节
     *
     * @param status     状态
     * @param executorId 执行人ID
     * @param startDate  开始日期
     * @return 环节
     */
    private EmpNode node(NodeStatusEnum status, String executorId, LocalDate startDate) {
        EmpNode node = new EmpNode();
        node.setId(9001L);
        node.setDataId("A001_E10086");
        node.setNodeType(NodeTypeEnum.TARGET_CONFIRM.getCode());
        node.setStatus(status.getCode());
        node.setExecutorId(executorId);
        node.setStartDate(startDate);
        node.setEndDate(startDate.plusDays(10));
        return node;
    }
}
