package com.epm.probation.biz.service.impl;

import com.epm.probation.api.dto.NodeDueCandidate;
import com.epm.probation.api.enums.CalcSourceEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.biz.mapper.EmpItemMapper;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.service.IAssessmentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 环节自动确认服务测试
 *
 * <p>核心断言只有两条：状态没推进时不能记「已确认」，记账位只能在目标确认
 * 真正确认成功后置位。两者错一个，结果确认环节就会提前放行或永远不放行。
 */
class NodeAutoConfirmServiceImplTest {

    private final EmpNodeMapper nodeMapper = mock(EmpNodeMapper.class);

    private final EmpItemMapper itemMapper = mock(EmpItemMapper.class);

    private final IAssessmentService assessmentService = mock(IAssessmentService.class);

    private final NodeAutoConfirmServiceImpl service = new NodeAutoConfirmServiceImpl(nodeMapper,
            itemMapper, assessmentService);

    @Test
    @DisplayName("目标确认推进成功时置内部记账位")
    void confirm_targetNodeUpdated_marksAccounted() {
        NodeDueCandidate candidate = candidate(8001L, NodeTypeEnum.TARGET_CONFIRM, 9001L);
        when(nodeMapper.completeNode(8001L)).thenReturn(1);

        assertTrue(service.confirm(candidate));
        verify(itemMapper).markAccounted(9001L);
    }

    @Test
    @DisplayName("结果确认推进成功时不置内部记账位")
    void confirm_resultNodeUpdated_doesNotMarkAccounted() {
        NodeDueCandidate candidate = candidate(8002L, NodeTypeEnum.RESULT_CONFIRM, 9001L);
        when(nodeMapper.completeNode(8002L)).thenReturn(1);

        assertTrue(service.confirm(candidate));
        verify(itemMapper, never()).markAccounted(9001L);
        verify(assessmentService).calculate("A_1", CalcSourceEnum.NODE_COMPLETE.getCode());
    }

    @Test
    @DisplayName("状态未推进（已被人工确认）时返回 false 且不记账")
    void confirm_noRowUpdated_returnsFalseAndSkipsAccounting() {
        NodeDueCandidate candidate = candidate(8001L, NodeTypeEnum.TARGET_CONFIRM, 9001L);
        when(nodeMapper.completeNode(8001L)).thenReturn(0);

        assertFalse(service.confirm(candidate));
        verifyNoInteractions(itemMapper);
    }

    @Test
    @DisplayName("目标确认缺少事项ID时只确认环节，不记账")
    void confirm_targetNodeWithoutItem_skipsAccounting() {
        NodeDueCandidate candidate = candidate(8001L, NodeTypeEnum.TARGET_CONFIRM, null);
        when(nodeMapper.completeNode(8001L)).thenReturn(1);

        assertTrue(service.confirm(candidate));
        verifyNoInteractions(itemMapper);
    }

    /**
     * 构造候选环节
     *
     * @param nodeId   环节主键
     * @param nodeType 环节类型
     * @param itemId   事项主键，可为 null
     * @return 候选环节
     */
    private NodeDueCandidate candidate(Long nodeId, NodeTypeEnum nodeType, Long itemId) {
        NodeDueCandidate candidate = new NodeDueCandidate();
        candidate.setId(nodeId);
        candidate.setDataId("A_1");
        candidate.setNodeType(nodeType.getCode());
        candidate.setItemId(itemId);
        return candidate;
    }
}
