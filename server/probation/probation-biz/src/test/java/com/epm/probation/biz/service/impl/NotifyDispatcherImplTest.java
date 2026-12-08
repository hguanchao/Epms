package com.epm.probation.biz.service.impl;

import com.epm.probation.api.constant.NotifyStatusConst;
import com.epm.probation.api.dto.notify.NotifyMessage;
import com.epm.probation.api.entity.NotifyLog;
import com.epm.probation.biz.adapter.INotifyPublisher;
import com.epm.probation.biz.adapter.NotifyResult;
import com.epm.probation.biz.config.NotifyProperties;
import com.epm.probation.biz.service.INotifyLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNotNull;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 通知投递编排测试
 *
 * <p>核心断言：先记账后投递、MQ 与本地直发的状态差异、失败退避与死信。
 */
class NotifyDispatcherImplTest {

    private static final long NOTIFY_ID = 100L;

    private INotifyPublisher publisher;

    private INotifyLogService notifyLogService;

    private NotifyDispatcherImpl dispatcher;

    private NotifyMessage message;

    @BeforeEach
    void setUp() {
        publisher = Mockito.mock(INotifyPublisher.class);
        notifyLogService = Mockito.mock(INotifyLogService.class);
        NotifyProperties properties = new NotifyProperties();
        properties.setMaxRetry(3);
        dispatcher = new NotifyDispatcherImpl(publisher, notifyLogService, properties);
        message = NotifyMessage.mail("E20001", "李四", "lisi@example.com", "主题", "<p>正文</p>");
        when(publisher.channelName()).thenReturn("MAIL");
        doAnswer(invocation -> {
            NotifyLog draft = invocation.getArgument(0);
            draft.setId(NOTIFY_ID);
            return null;
        }).when(notifyLogService).record(any());
    }

    @Test
    @DisplayName("本地直发成功：记账为待投递后推进到成功")
    void dispatch_localSuccess_marksSuccess() {
        when(publisher.mqEnabled()).thenReturn(false);
        when(publisher.publish(eq(NOTIFY_ID), any())).thenReturn(new NotifyResult(true, "MAIL", null));

        NotifyResult result = dispatcher.dispatch(new NotifyLog(), message);

        verify(notifyLogService).record(any());
        verify(notifyLogService).updateDelivery(eq(NOTIFY_ID), eq(NotifyStatusConst.SUCCESS),
                isNull(), eq(0), isNull());
        verify(publisher).publish(eq(NOTIFY_ID), any());
        org.junit.jupiter.api.Assertions.assertTrue(result.success());
    }

    @Test
    @DisplayName("MQ 投递成功：推进到已投递待消费，而不是成功")
    void dispatch_mqSuccess_marksDispatched() {
        when(publisher.mqEnabled()).thenReturn(true);
        when(publisher.publish(eq(NOTIFY_ID), any())).thenReturn(new NotifyResult(true, "MAIL_MQ", null));

        dispatcher.dispatch(new NotifyLog(), message);

        verify(notifyLogService).updateDelivery(eq(NOTIFY_ID), eq(NotifyStatusConst.DISPATCHED),
                isNull(), eq(0), isNull());
    }

    @Test
    @DisplayName("首次投递失败：记失败并设置退避时间")
    void dispatch_firstFailure_setsRetryTime() {
        when(publisher.publish(eq(NOTIFY_ID), any()))
                .thenReturn(new NotifyResult(false, "MAIL", "SMTP 超时"));

        dispatcher.dispatch(new NotifyLog(), message);

        verify(notifyLogService).updateDelivery(eq(NOTIFY_ID), eq(NotifyStatusConst.FAILED),
                eq("SMTP 超时"), eq(1), isNotNull());
    }

    @Test
    @DisplayName("达到重试上限置死信")
    void dispatch_beyondMaxRetry_marksDead() {
        NotifyProperties properties = new NotifyProperties();
        properties.setMaxRetry(1);
        dispatcher = new NotifyDispatcherImpl(publisher, notifyLogService, properties);
        when(publisher.publish(eq(NOTIFY_ID), any()))
                .thenReturn(new NotifyResult(false, "MAIL", "SMTP 超时"));

        dispatcher.dispatch(new NotifyLog(), message);

        verify(notifyLogService).updateDelivery(eq(NOTIFY_ID), eq(NotifyStatusConst.DEAD),
                eq("SMTP 超时"), eq(1), isNull());
    }

    @Test
    @DisplayName("补偿重投时 payload 缺失直接置死信，不再投递")
    void redispatch_missingPayload_marksDead() {
        NotifyLog logEntry = new NotifyLog();
        logEntry.setId(NOTIFY_ID);
        logEntry.setRetryCount(1);

        dispatcher.redispatch(logEntry);

        verify(notifyLogService).updateDelivery(eq(NOTIFY_ID), eq(NotifyStatusConst.DEAD),
                eq("消息快照缺失，无法重投"), eq(1), isNull());
        verify(publisher, never()).publish(anyLong(), any());
    }

    @Test
    @DisplayName("补偿重投成功时把重试计数带入状态")
    void redispatch_success_keepsRetryCount() {
        NotifyLog logEntry = new NotifyLog();
        logEntry.setId(NOTIFY_ID);
        logEntry.setRetryCount(2);
        logEntry.setPayload("{\"channel\":\"MAIL\",\"receiverId\":\"E20001\","
                + "\"receiverName\":\"李四\",\"to\":\"lisi@example.com\","
                + "\"subject\":\"主题\",\"html\":\"<p>正文</p>\"}");
        when(publisher.mqEnabled()).thenReturn(false);
        when(publisher.publish(eq(NOTIFY_ID), any())).thenReturn(new NotifyResult(true, "MAIL", null));

        dispatcher.redispatch(logEntry);

        verify(notifyLogService).updateDelivery(eq(NOTIFY_ID), eq(NotifyStatusConst.SUCCESS),
                isNull(), eq(2), isNull());
    }
}
