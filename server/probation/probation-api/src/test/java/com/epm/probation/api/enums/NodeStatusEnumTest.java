package com.epm.probation.api.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 环节状态枚举测试
 *
 * <p>重点覆盖 {@code null} 与未定义取值：跑批任务会读到历史脏数据，
 * 这些分支一旦抛异常，整批扫描会中断。
 */
class NodeStatusEnumTest {

    @Test
    @DisplayName("已完成、已终止判定为终态")
    void isFinal_completedOrTerminated_returnsTrue() {
        assertTrue(NodeStatusEnum.isFinal(NodeStatusEnum.COMPLETED.getCode()));
        assertTrue(NodeStatusEnum.isFinal(NodeStatusEnum.TERMINATED.getCode()));
    }

    @Test
    @DisplayName("待开始、进行中、已超期不是终态")
    void isFinal_activeStatuses_returnsFalse() {
        assertFalse(NodeStatusEnum.isFinal(NodeStatusEnum.PENDING.getCode()));
        assertFalse(NodeStatusEnum.isFinal(NodeStatusEnum.IN_PROGRESS.getCode()));
        assertFalse(NodeStatusEnum.isFinal(NodeStatusEnum.OVERDUE.getCode()));
    }

    @Test
    @DisplayName("状态为空或未定义时判定为非终态，不抛异常")
    void isFinal_unknownCode_returnsFalse() {
        assertFalse(NodeStatusEnum.isFinal(null));
        assertFalse(NodeStatusEnum.isFinal(99));
    }

    @Test
    @DisplayName("未定义取值查枚举返回 null")
    void of_unknownCode_returnsNull() {
        assertNull(NodeStatusEnum.of(99));
        assertNull(NodeStatusEnum.of(null));
        assertEquals(NodeStatusEnum.IN_PROGRESS, NodeStatusEnum.of(2));
    }
}
