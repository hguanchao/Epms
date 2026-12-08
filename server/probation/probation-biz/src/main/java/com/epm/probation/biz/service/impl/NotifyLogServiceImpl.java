package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.utils.DateUtil;
import com.epm.probation.api.constant.NotifyStatusConst;
import com.epm.probation.api.entity.NotifyLog;
import com.epm.probation.biz.mapper.NotifyLogMapper;
import com.epm.probation.biz.service.INotifyLogService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 通知记录实现（本地消息表）
 */
@AllArgsConstructor
@Service
public class NotifyLogServiceImpl implements INotifyLogService {

    private final NotifyLogMapper notifyLogMapper;

    @Override
    public void record(NotifyLog log) {
        log.setId(IdWorker.getId());
        if (log.getStatus() == null) {
            log.setStatus(NotifyStatusConst.PENDING);
        }
        if (log.getRetryCount() == null) {
            log.setRetryCount(0);
        }
        if (log.getSendTime() == null) {
            log.setSendTime(DateUtil.now());
        }
        notifyLogMapper.insert(log);
    }

    @Override
    public NotifyLog getById(Long id) {
        return id == null ? null : notifyLogMapper.selectById(id);
    }

    @Override
    public boolean updateDelivery(Long id, int status, String failReason, int retryCount, Date nextRetryTime) {
        return notifyLogMapper.update(null, Wrappers.<NotifyLog>lambdaUpdate()
                .eq(NotifyLog::getId, id)
                .set(NotifyLog::getStatus, status)
                .set(NotifyLog::getFailReason, failReason)
                .set(NotifyLog::getRetryCount, retryCount)
                .set(NotifyLog::getNextRetryTime, nextRetryTime)
                .set(status == NotifyStatusConst.SUCCESS, NotifyLog::getSendTime, DateUtil.now())
                .set(NotifyLog::getUpdateTime, DateUtil.now())) > 0;
    }

    @Override
    public List<NotifyLog> listRetryable(Date now, int maxRetry, int limit) {
        return notifyLogMapper.selectList(Wrappers.<NotifyLog>lambdaQuery()
                .in(NotifyLog::getStatus, NotifyStatusConst.PENDING, NotifyStatusConst.FAILED)
                .lt(NotifyLog::getRetryCount, maxRetry)
                .and(wrapper -> wrapper.isNull(NotifyLog::getNextRetryTime)
                        .or().le(NotifyLog::getNextRetryTime, now))
                .orderByAsc(NotifyLog::getCreateTime)
                .last("LIMIT " + Math.max(limit, 1)));
    }
}
