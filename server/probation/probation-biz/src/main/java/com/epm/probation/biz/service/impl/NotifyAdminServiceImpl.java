package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.constant.NotifyStatusConst;
import com.epm.probation.api.dto.query.NotifyLogQuery;
import com.epm.probation.api.entity.NotifyLog;
import com.epm.probation.api.vo.NotifyLogVO;
import com.epm.probation.biz.adapter.NotifyResult;
import com.epm.probation.biz.mapper.NotifyLogMapper;
import com.epm.probation.biz.service.INotifyAdminService;
import com.epm.probation.biz.service.INotifyDispatcher;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Objects;

/**
 * 通知记录管理实现
 */
@AllArgsConstructor
@Service
public class NotifyAdminServiceImpl implements INotifyAdminService {

    private final NotifyLogMapper notifyLogMapper;

    private final INotifyDispatcher dispatcher;

    @Override
    public IPage<NotifyLogVO> page(NotifyLogQuery query) {
        NotifyLogQuery safe = query == null ? new NotifyLogQuery() : query;
        LocalDate from = parseDate(safe.getBizDateFrom());
        LocalDate to = parseDate(safe.getBizDateTo());
        Page<NotifyLog> page = notifyLogMapper.selectPage(
                new Page<>(safe.safePageNo(), safe.safePageSize()),
                Wrappers.<NotifyLog>lambdaQuery()
                        .eq(safe.getNotifyType() != null, NotifyLog::getNotifyType, safe.getNotifyType())
                        .eq(safe.getStatus() != null, NotifyLog::getStatus, safe.getStatus())
                        .eq(StrUtil.isNotBlank(safe.getReceiverId()),
                                NotifyLog::getReceiverId, safe.getReceiverId())
                        .like(StrUtil.isNotBlank(safe.getReceiverName()),
                                NotifyLog::getReceiverName, safe.getReceiverName())
                        .ge(from != null, NotifyLog::getBizDate, from)
                        .le(to != null, NotifyLog::getBizDate, to)
                        .orderByDesc(NotifyLog::getCreateTime));
        return page.convert(this::toVo);
    }

    @Override
    public NotifyResult retry(Long id) {
        NotifyLog logEntry = notifyLogMapper.selectById(id);
        if (logEntry == null) {
            throw new ServiceException("通知记录不存在");
        }
        if (Objects.equals(logEntry.getStatus(), NotifyStatusConst.SUCCESS)) {
            throw new ServiceException("该通知已成功发送，无需重投");
        }
        if (StrUtil.isBlank(logEntry.getPayload())) {
            throw new ServiceException("该通知缺少消息快照，无法重投（历史数据）");
        }
        return dispatcher.redispatch(logEntry);
    }

    private NotifyLogVO toVo(NotifyLog entity) {
        NotifyLogVO vo = new NotifyLogVO();
        vo.setId(entity.getId());
        vo.setDataId(entity.getDataId());
        vo.setNotifyType(entity.getNotifyType());
        vo.setNotifyTypeName(notifyTypeName(entity.getNotifyType()));
        vo.setBizDate(entity.getBizDate());
        vo.setReceiverId(entity.getReceiverId());
        vo.setReceiverName(entity.getReceiverName());
        vo.setChannel(entity.getChannel());
        vo.setContent(entity.getContent());
        vo.setStatus(entity.getStatus());
        vo.setStatusName(statusName(entity.getStatus()));
        vo.setFailReason(entity.getFailReason());
        vo.setRetryCount(entity.getRetryCount());
        vo.setNextRetryTime(entity.getNextRetryTime());
        vo.setSendTime(entity.getSendTime());
        vo.setRetryable(Objects.equals(entity.getStatus(), NotifyStatusConst.FAILED)
                || Objects.equals(entity.getStatus(), NotifyStatusConst.DEAD));
        return vo;
    }

    private String notifyTypeName(Integer type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case 1 -> "催办";
            case 2 -> "预警";
            case 3 -> "祝贺信";
            default -> String.valueOf(type);
        };
    }

    private String statusName(Integer status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case NotifyStatusConst.PENDING -> "待投递";
            case NotifyStatusConst.SUCCESS -> "成功";
            case NotifyStatusConst.FAILED -> "失败待重试";
            case NotifyStatusConst.DEAD -> "死信";
            case NotifyStatusConst.DISPATCHED -> "已投递待消费";
            default -> String.valueOf(status);
        };
    }

    private LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text);
        } catch (Exception e) {
            return null;
        }
    }
}
