package com.epm.probation.biz.service.impl;

import com.epm.probation.biz.mapper.EmpItemMapper;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 事项状态测试
 *
 * <p>事项完成必须由环节状态推导，不能由调用方直接置位：否则漏判一个环节，
 * 事项就会提前完成，评估状态也跟着提前变「已完成」。
 */
class EmpItemServiceImplTest {

    private final EmpItemMapper itemMapper = mock(EmpItemMapper.class);

    private final EmpNodeMapper nodeMapper = mock(EmpNodeMapper.class);

    private final EmpItemServiceImpl service = new EmpItemServiceImpl(nodeMapper);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "baseMapper", itemMapper);
    }

    @Test
    @DisplayName("环节全部终态时事项置已完成")
    void tryComplete_allNodesFinal_completed() {
        when(nodeMapper.countUnfinishedByItem(7001L)).thenReturn(0);
        when(itemMapper.markCompleted(7001L)).thenReturn(1);

        assertTrue(service.tryComplete(7001L));
    }

    @Test
    @DisplayName("仍有未完成环节时不改事项状态")
    void tryComplete_unfinishedNode_returnsFalse() {
        when(nodeMapper.countUnfinishedByItem(7001L)).thenReturn(1);

        assertFalse(service.tryComplete(7001L));
        verify(itemMapper, never()).markCompleted(7001L);
    }

    @Test
    @DisplayName("事项已是终态时重复调用返回 false")
    void tryComplete_alreadyCompleted_returnsFalse() {
        when(nodeMapper.countUnfinishedByItem(7001L)).thenReturn(0);
        when(itemMapper.markCompleted(7001L)).thenReturn(0);

        assertFalse(service.tryComplete(7001L));
    }
}
