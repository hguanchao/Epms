package com.epm.probation.biz.service.impl;

import com.epm.common.core.utils.JsonUtil;
import com.epm.probation.api.constant.NotifyStatusConst;
import com.epm.probation.api.dto.notify.NotifyMessage;
import com.epm.probation.api.entity.NotifyLog;
import com.epm.probation.biz.adapter.INotifyPublisher;
import com.epm.probation.biz.adapter.NotifyResult;
import com.epm.probation.biz.config.NotifyProperties;
import com.epm.probation.biz.domain.NotifyRetryPolicy;
import com.epm.probation.biz.service.INotifyDispatcher;
import com.epm.probation.biz.service.INotifyLogService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;

/**
 * 通知投递编排实现
 */
@Slf4j
@AllArgsConstructor
@Service
public class NotifyDispatcherImpl implements INotifyDispatcher {

    private final INotifyPublisher publisher;

    private final INotifyLogService notifyLogService;

    private final NotifyProperties properties;

    @Override
    public NotifyResult dispatch(NotifyLog draft, NotifyMessage message) {
        draft.setStatus(NotifyStatusConst.PENDING);
        draft.setRetryCount(0);
        draft.setPayload(JsonUtil.toJson(message));
        notifyLogService.record(draft);
        return deliver(draft.getId(), message, 0);
    }

    @Override
    public NotifyResult redispatch(NotifyLog logEntry) {
        int retryCount = logEntry.getRetryCount() == null ? 0 : logEntry.getRetryCount();
        NotifyMessage message = parsePayload(logEntry);
        if (message == null) {
            notifyLogService.updateDelivery(logEntry.getId(), NotifyStatusConst.DEAD,
                    "消息快照缺失，无法重投", retryCount, null);
            log.error("通知重投失败：payload 缺失 notifyId={}", logEntry.getId());
            return new NotifyResult(false, publisher.channelName(), "消息快照缺失");
        }
        return deliver(logEntry.getId(), message, retryCount);
    }

    private NotifyResult deliver(Long notifyId, NotifyMessage message, int retryCount) {
        NotifyResult result = publisher.publish(notifyId, message);
        if (result.success()) {
            // 本地直发：发送成功即终态；MQ：已入队，等消费者回执
            int status = publisher.mqEnabled()
                    ? NotifyStatusConst.DISPATCHED : NotifyStatusConst.SUCCESS;
            notifyLogService.updateDelivery(notifyId, status, null, retryCount, null);
            return result;
        }
        int nextRetry = retryCount + 1;
        if (NotifyRetryPolicy.shouldDead(nextRetry, properties.getMaxRetry())) {
            notifyLogService.updateDelivery(notifyId, NotifyStatusConst.DEAD,
                    result.failReason(), nextRetry, null);
            log.error("通知投递进入死信 notifyId={}, reason={}", notifyId, result.failReason());
        } else {
            notifyLogService.updateDelivery(notifyId, NotifyStatusConst.FAILED,
                    result.failReason(), nextRetry,
                    NotifyRetryPolicy.nextRetryTime(nextRetry, new Date()));
        }
        return result;
    }

    private NotifyMessage parsePayload(NotifyLog logEntry) {
        if (logEntry.getPayload() == null || logEntry.getPayload().isBlank()) {
            return null;
        }
        try {
            return JsonUtil.toBean(logEntry.getPayload(), NotifyMessage.class);
        } catch (Exception e) {
            log.error("通知 payload 解析失败 notifyId={}", logEntry.getId(), e);
            return null;
        }
    }
}
