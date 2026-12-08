package com.epm.probation.biz.service.impl;

import com.epm.common.core.exception.ServiceException;
import com.epm.probation.api.constant.NotifyStatusConst;
import com.epm.probation.api.entity.NotifyLog;
import com.epm.probation.biz.adapter.NotifyResult;
import com.epm.probation.biz.mapper.NotifyLogMapper;
import com.epm.probation.biz.service.INotifyDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 通知记录管理测试
 */
class NotifyAdminServiceImplTest {

    private NotifyLogMapper notifyLogMapper;

    private INotifyDispatcher dispatcher;

    private NotifyAdminServiceImpl service;

    @BeforeEach
    void setUp() {
        notifyLogMapper = Mockito.mock(NotifyLogMapper.class);
        dispatcher = Mockito.mock(INotifyDispatcher.class);
        service = new NotifyAdminServiceImpl(notifyLogMapper, dispatcher);
    }

    @Test
    @DisplayName("已成功的通知拒绝重投")
    void retry_success_throws() {
        NotifyLog logEntry = new NotifyLog();
        logEntry.setId(1L);
        logEntry.setStatus(NotifyStatusConst.SUCCESS);
        when(notifyLogMapper.selectById(1L)).thenReturn(logEntry);

        assertThrows(ServiceException.class, () -> service.retry(1L));
    }

    @Test
    @DisplayName("缺少消息快照的历史数据拒绝重投")
    void retry_missingPayload_throws() {
        NotifyLog logEntry = new NotifyLog();
        logEntry.setId(2L);
        logEntry.setStatus(NotifyStatusConst.DEAD);
        when(notifyLogMapper.selectById(2L)).thenReturn(logEntry);

        assertThrows(ServiceException.class, () -> service.retry(2L));
    }

    @Test
    @DisplayName("死信记录可重投并返回投递结果")
    void retry_dead_redispatches() {
        NotifyLog logEntry = new NotifyLog();
        logEntry.setId(3L);
        logEntry.setStatus(NotifyStatusConst.DEAD);
        logEntry.setPayload("{\"channel\":\"MAIL\"}");
        when(notifyLogMapper.selectById(3L)).thenReturn(logEntry);
        when(dispatcher.redispatch(any())).thenReturn(new NotifyResult(true, "MAIL", null));

        NotifyResult result = service.retry(3L);

        assertTrue(result.success());
        verify(dispatcher).redispatch(logEntry);
    }
}
