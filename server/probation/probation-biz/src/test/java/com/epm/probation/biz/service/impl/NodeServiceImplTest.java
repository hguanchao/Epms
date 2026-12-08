package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.epm.common.core.exception.ServiceException;
import com.epm.probation.api.entity.EmpNode;
import com.epm.probation.api.entity.NodeRecord;
import com.epm.probation.api.enums.CalcSourceEnum;
import com.epm.probation.api.enums.NodeActionEnum;
import com.epm.probation.api.enums.NodeStatusEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.mapper.NodeRecordMapper;
import com.epm.probation.biz.service.IAssessmentService;
import com.epm.probation.biz.service.IEmpItemService;
import com.epm.probation.biz.service.IEmployeeIdentityService;
import com.epm.probation.biz.service.IEmployeeService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 环节确认测试
 *
 * <p>确认不是一个 UPDATE，而是一串连带动作：写时间轴、置记账位、推进下一环节、
 * 完成事项并回流评估状态。少任何一步都会留下「环节完成了但事项没完成」的中间态。
 */
class NodeServiceImplTest {

    private static final String DATA_ID = "A001_E10086";

    private static final String OPERATOR = "E10086";

    private final EmpNodeMapper nodeMapper = mock(EmpNodeMapper.class);

    private final NodeRecordMapper recordMapper = mock(NodeRecordMapper.class);

    private final IEmpItemService empItemService = mock(IEmpItemService.class);

    private final IEmployeeService employeeService = mock(IEmployeeService.class);

    private final IEmployeeIdentityService identityService = mock(IEmployeeIdentityService.class);

    private final IAssessmentService assessmentService = mock(IAssessmentService.class);

    private final NodeServiceImpl service = new NodeServiceImpl(identityService, empItemService,
            employeeService, assessmentService, recordMapper);

    /**
     * 单测里没有 MyBatis 运行时，lambda 条件需要先初始化实体元信息，否则取不到列名缓存
     */
    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                EmpNode.class);
    }

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "baseMapper", nodeMapper);
        when(identityService.currentEmpId()).thenReturn(OPERATOR);
        when(identityService.currentEmpName()).thenReturn("张三");
        when(nodeMapper.update(isNull(), any(Wrapper.class))).thenReturn(1);
        when(nodeMapper.startPendingByDataId(any(), any())).thenReturn(1);
        when(empItemService.tryComplete(any())).thenReturn(true);
        when(empItemService.hasUnfinished(DATA_ID)).thenReturn(false);
    }

    @Test
    @DisplayName("目标确认成功后写流程记录、置记账位并推进下一环节")
    void confirm_targetConfirm_writesRecordAndAdvances() {
        EmpNode node = node(NodeTypeEnum.TARGET_CONFIRM, NodeStatusEnum.IN_PROGRESS);
        when(nodeMapper.selectById(9001L)).thenReturn(node);

        service.confirm(9001L, DATA_ID, "目标已对齐");

        ArgumentCaptor<NodeRecord> captor = ArgumentCaptor.forClass(NodeRecord.class);
        verify(recordMapper).insert(captor.capture());
        assertEquals(NodeActionEnum.MANUAL_CONFIRM.getCode(), captor.getValue().getActionType());
        assertEquals(OPERATOR, captor.getValue().getOperatorId());
        assertEquals("张三", captor.getValue().getOperatorName());
        assertEquals("目标已对齐", captor.getValue().getRemark());

        verify(empItemService).touchInProgress(7001L);
        verify(empItemService).markAccounted(7001L);
        verify(nodeMapper).startPendingByDataId(eq(DATA_ID), any(LocalDate.class));
        verify(empItemService).tryComplete(7001L);
        verify(employeeService).markAssessCompleted(DATA_ID);
    }

    @Test
    @DisplayName("结果确认完成不置终评记账位")
    void confirm_resultConfirm_doesNotMarkAccounted() {
        EmpNode node = node(NodeTypeEnum.RESULT_CONFIRM, NodeStatusEnum.OVERDUE);
        when(nodeMapper.selectById(9002L)).thenReturn(node);

        service.confirm(9002L, DATA_ID, null);

        verify(empItemService, never()).markAccounted(any());
        verify(assessmentService).calculate(DATA_ID, CalcSourceEnum.NODE_COMPLETE.getCode());
        verify(recordMapper).insert(any(NodeRecord.class));
    }

    @Test
    @DisplayName("已完成的环节重复确认直接返回，不写记录也不改状态")
    void confirm_alreadyCompleted_idempotent() {
        EmpNode node = node(NodeTypeEnum.TARGET_CONFIRM, NodeStatusEnum.COMPLETED);
        when(nodeMapper.selectById(9001L)).thenReturn(node);

        service.confirm(9001L, DATA_ID, null);

        verify(nodeMapper, never()).update(any(), any(Wrapper.class));
        verify(recordMapper, never()).insert(any(NodeRecord.class));
        verify(empItemService, never()).markAccounted(any());
    }

    @Test
    @DisplayName("非执行人确认被拒且不产生任何写入")
    void confirm_notExecutor_rejected() {
        EmpNode node = node(NodeTypeEnum.TARGET_CONFIRM, NodeStatusEnum.IN_PROGRESS);
        node.setExecutorId("E99999");
        when(nodeMapper.selectById(9001L)).thenReturn(node);

        ServiceException error = assertThrows(ServiceException.class,
                () -> service.confirm(9001L, DATA_ID, null));

        assertEquals("当前用户不是该环节执行人", error.getMessage());
        verify(nodeMapper, never()).update(any(), any(Wrapper.class));
        verify(recordMapper, never()).insert(any(NodeRecord.class));
    }

    @Test
    @DisplayName("nodeId 与 dataId 不匹配时按不存在处理，防越权探测")
    void confirm_dataIdMismatch_rejected() {
        EmpNode node = node(NodeTypeEnum.TARGET_CONFIRM, NodeStatusEnum.IN_PROGRESS);
        when(nodeMapper.selectById(9001L)).thenReturn(node);

        ServiceException error = assertThrows(ServiceException.class,
                () -> service.confirm(9001L, "A999_E99999", null));

        assertEquals("环节不存在", error.getMessage());
    }

    @Test
    @DisplayName("并发确认时后到请求看到已完成，按幂等返回")
    void confirm_concurrentAlreadyCompleted_returnsQuietly() {
        EmpNode running = node(NodeTypeEnum.TARGET_CONFIRM, NodeStatusEnum.IN_PROGRESS);
        EmpNode completed = node(NodeTypeEnum.TARGET_CONFIRM, NodeStatusEnum.COMPLETED);
        when(nodeMapper.selectById(9001L)).thenReturn(running, completed);
        when(nodeMapper.update(isNull(), any(Wrapper.class))).thenReturn(0);

        service.confirm(9001L, DATA_ID, null);

        verify(recordMapper, never()).insert(any(NodeRecord.class));
        verify(empItemService, never()).markAccounted(any());
    }

    @Test
    @DisplayName("并发确认时状态被改成已终止，提示刷新而不是静默成功")
    void confirm_concurrentTerminated_throws() {
        EmpNode running = node(NodeTypeEnum.TARGET_CONFIRM, NodeStatusEnum.IN_PROGRESS);
        EmpNode terminated = node(NodeTypeEnum.TARGET_CONFIRM, NodeStatusEnum.TERMINATED);
        when(nodeMapper.selectById(9001L)).thenReturn(running, terminated);
        when(nodeMapper.update(isNull(), any(Wrapper.class))).thenReturn(0);

        ServiceException error = assertThrows(ServiceException.class,
                () -> service.confirm(9001L, DATA_ID, null));

        assertTrue(error.getMessage().contains("请刷新"));
    }

    /**
     * 构造环节
     *
     * @param type   环节类型
     * @param status 状态
     * @return 环节
     */
    private EmpNode node(NodeTypeEnum type, NodeStatusEnum status) {
        EmpNode node = new EmpNode();
        node.setId(type == NodeTypeEnum.TARGET_CONFIRM ? 9001L : 9002L);
        node.setDataId(DATA_ID);
        node.setItemId(7001L);
        node.setNodeType(type.getCode());
        node.setStatus(status.getCode());
        node.setExecutorId(OPERATOR);
        node.setStartDate(LocalDate.now().minusDays(3));
        node.setEndDate(LocalDate.now().plusDays(3));
        return node;
    }
}
