package com.epm.probation.biz.service.impl;

import com.epm.probation.api.constant.NotifyStatusConst;
import com.epm.probation.api.dto.notify.NotifyMessage;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.NotifyLog;
import com.epm.probation.api.entity.Staff;
import com.epm.probation.biz.adapter.NotifyResult;
import com.epm.probation.biz.domain.HrbpAlertType;
import com.epm.probation.biz.mapper.NotifyLogMapper;
import com.epm.probation.biz.service.INotifyDispatcher;
import com.epm.probation.biz.service.INotifyLogService;
import com.epm.probation.biz.service.IStaffService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * HRBP 告警测试
 */
class HrbpNoticeServiceImplTest {

    private IStaffService staffService;

    private INotifyDispatcher dispatcher;

    private INotifyLogService notifyLogService;

    private NotifyLogMapper notifyLogMapper;

    private HrbpNoticeServiceImpl service;

    private Employee employee;

    @BeforeEach
    void setUp() {
        staffService = Mockito.mock(IStaffService.class);
        dispatcher = Mockito.mock(INotifyDispatcher.class);
        notifyLogService = Mockito.mock(INotifyLogService.class);
        notifyLogMapper = Mockito.mock(NotifyLogMapper.class);
        service = new HrbpNoticeServiceImpl(staffService, dispatcher, notifyLogService, notifyLogMapper);

        employee = new Employee();
        employee.setDataId("A001_E10086");
        employee.setEmpId("E10086");
        employee.setEmpName("张伟");
        employee.setDeptName("研发中心");
        employee.setExpectedRegularDate(java.time.LocalDate.of(2026, 12, 1));
        when(notifyLogMapper.selectCount(any())).thenReturn(0L);
        when(dispatcher.dispatch(any(), any())).thenReturn(new NotifyResult(true, "MAIL", null));
    }

    @Test
    @DisplayName("未配置 HRBP：写死信，不投递")
    void alert_noHrbp_deadLog() {
        service.alert(employee, HrbpAlertType.MATCH_ERROR, "岗位状态无法判定");

        ArgumentCaptor<NotifyLog> captor = ArgumentCaptor.forClass(NotifyLog.class);
        verify(notifyLogService).record(captor.capture());
        assertEquals(NotifyStatusConst.DEAD, captor.getValue().getStatus());
        assertEquals("NA", captor.getValue().getReceiverId());
        assertTrue(captor.getValue().getFailReason().contains("未配置 HRBP"));
        verify(dispatcher, never()).dispatch(any(), any());
    }

    @Test
    @DisplayName("HRBP 未维护邮箱：写死信，不投递")
    void alert_noEmail_deadLog() {
        employee.setHrbpId("E20001");
        employee.setHrbpName("王HR");
        Staff hrbp = new Staff();
        hrbp.setEmpId("E20001");
        hrbp.setEmpName("王HR");
        when(staffService.findByEmpId("E20001")).thenReturn(hrbp);

        service.alert(employee, HrbpAlertType.VERIFY_ABNORMAL, "考核数据缺失");

        ArgumentCaptor<NotifyLog> captor = ArgumentCaptor.forClass(NotifyLog.class);
        verify(notifyLogService).record(captor.capture());
        assertEquals(NotifyStatusConst.DEAD, captor.getValue().getStatus());
        assertTrue(captor.getValue().getFailReason().contains("HRBP 未维护邮箱"));
        verify(dispatcher, never()).dispatch(any(), any());
    }

    @Test
    @DisplayName("HRBP 有邮箱：按 MAIL 投递，data_id 带类型后缀")
    void alert_withEmail_dispatch() {
        employee.setHrbpId("E20001");
        employee.setHrbpName("王HR");
        Staff hrbp = new Staff();
        hrbp.setEmpId("E20001");
        hrbp.setEmpName("王HR");
        hrbp.setEmail("wanghr@example.com");
        when(staffService.findByEmpId("E20001")).thenReturn(hrbp);

        service.alert(employee, HrbpAlertType.LAUNCH_FAILED, "流程网关超时");

        ArgumentCaptor<NotifyLog> logCaptor = ArgumentCaptor.forClass(NotifyLog.class);
        ArgumentCaptor<NotifyMessage> msgCaptor = ArgumentCaptor.forClass(NotifyMessage.class);
        verify(dispatcher).dispatch(logCaptor.capture(), msgCaptor.capture());
        assertEquals("A001_E10086#HRBP_LAUNCH", logCaptor.getValue().getDataId());
        assertEquals("E20001", logCaptor.getValue().getReceiverId());
        assertEquals("wanghr@example.com", msgCaptor.getValue().to());
        assertTrue(msgCaptor.getValue().subject().contains("转正自动发起失败"));
    }

    @Test
    @DisplayName("当天已发过同类告警：幂等跳过")
    void alert_alreadySentToday_skipped() {
        employee.setHrbpId("E20001");
        when(notifyLogMapper.selectCount(any())).thenReturn(1L);

        service.alert(employee, HrbpAlertType.VERIFY_ABNORMAL, "考核数据缺失");

        verify(dispatcher, never()).dispatch(any(), any());
    }
}
