package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.constant.NotifyStatusConst;
import com.epm.probation.api.dto.notify.NotifyMessage;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.NotifyLog;
import com.epm.probation.api.entity.Staff;
import com.epm.probation.biz.domain.HrbpAlertType;
import com.epm.probation.biz.domain.NoticeContentBuilder;
import com.epm.probation.biz.domain.NoticeContentBuilder.NoticeMail;
import com.epm.probation.biz.mapper.NotifyLogMapper;
import com.epm.probation.biz.service.IHrbpNoticeService;
import com.epm.probation.biz.service.INotifyDispatcher;
import com.epm.probation.biz.service.INotifyLogService;
import com.epm.probation.biz.service.IStaffService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * HRBP 告警实现
 *
 * <p>复用通知投递链路（本地消息表 + 可选 MQ），因此告警同样具备失败重投能力。
 * 缺 HRBP 或邮箱属于无法投递的永久失败，直接置死信，便于按数据治理。
 */
@Slf4j
@AllArgsConstructor
@Service
public class HrbpNoticeServiceImpl implements IHrbpNoticeService {

    /**
     * 通知类型：预警（HRBP 告警归入预警）
     */
    private static final int NOTIFY_WARNING = 2;

    private static final String DATA_SUFFIX = "#HRBP_";

    /**
     * 未配置 HRBP 时的占位接收人
     */
    private static final String UNKNOWN_HRBP = "NA";

    private static final int CONTENT_MAX_LENGTH = 2000;

    private static final int REASON_MAX_LENGTH = 500;

    private final IStaffService staffService;

    private final INotifyDispatcher dispatcher;

    private final INotifyLogService notifyLogService;

    private final NotifyLogMapper notifyLogMapper;

    @Override
    public void alert(Employee employee, HrbpAlertType type, String detail) {
        if (employee == null || type == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            // 在事务内调用时推迟到提交后：SMTP 是网络 I/O，不能阻塞事务；回滚也不该发告警
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    safeAlert(employee, type, detail);
                }
            });
            return;
        }
        safeAlert(employee, type, detail);
    }

    private void safeAlert(Employee employee, HrbpAlertType type, String detail) {
        try {
            doAlert(employee, type, detail);
        } catch (DuplicateKeyException ignored) {
            log.info("HRBP 告警当天已发送 dataId={}, type={}", employee.getDataId(), type.getCode());
        } catch (Exception e) {
            // 告警是旁路动作，任何异常都不能影响发起/匹配主流程
            log.error("HRBP 告警发送异常 dataId={}, type={}", employee.getDataId(), type.getCode(), e);
        }
    }

    private void doAlert(Employee employee, HrbpAlertType type, String detail) {
        String logDataId = employee.getDataId() + DATA_SUFFIX + type.getCode();
        if (StrUtil.isBlank(employee.getHrbpId())) {
            writeDeadLog(employee, logDataId, UNKNOWN_HRBP, type, detail, "未配置 HRBP");
            return;
        }
        String hrbpId = employee.getHrbpId();
        if (alreadySentToday(logDataId, hrbpId)) {
            return;
        }
        Staff hrbp = staffService.findByEmpId(hrbpId);
        String email = hrbp == null ? null : hrbp.getEmail();
        if (StrUtil.isBlank(email)) {
            writeDeadLog(employee, logDataId, hrbpId, type, detail, "HRBP 未维护邮箱");
            return;
        }
        String hrbpName = StrUtil.isNotBlank(employee.getHrbpName())
                ? employee.getHrbpName()
                : (hrbp == null ? hrbpId : hrbp.getEmpName());
        NoticeMail mail = NoticeContentBuilder.hrbpAlert(employee, hrbpName, type, detail);
        NotifyMessage message = NotifyMessage.mail(hrbpId, hrbpName, email,
                mail.subject(), mail.html());
        dispatcher.dispatch(buildLog(employee, logDataId, hrbpId, hrbpName, mail), message);
    }

    private boolean alreadySentToday(String logDataId, String hrbpId) {
        Long count = notifyLogMapper.selectCount(Wrappers.<NotifyLog>lambdaQuery()
                .eq(NotifyLog::getDataId, logDataId)
                .eq(NotifyLog::getNotifyType, NOTIFY_WARNING)
                .apply("biz_date = CURDATE()")
                .eq(NotifyLog::getReceiverId, hrbpId));
        return count != null && count > 0;
    }

    private NotifyLog buildLog(Employee employee, String logDataId, String hrbpId,
                               String hrbpName, NoticeMail mail) {
        NotifyLog entity = new NotifyLog();
        entity.setDataId(logDataId);
        entity.setNotifyType(NOTIFY_WARNING);
        entity.setBizDate(DateUtil.now());
        entity.setReceiverId(hrbpId);
        entity.setReceiverName(hrbpName);
        entity.setChannel("MAIL");
        entity.setContent(truncate(mail.subject()));
        entity.setSendTime(DateUtil.now());
        return entity;
    }

    /**
     * 无法投递的永久失败：直接置死信，便于按数据治理（补 HRBP/邮箱）
     */
    private void writeDeadLog(Employee employee, String logDataId, String receiverId,
                              HrbpAlertType type, String detail, String reason) {
        NotifyLog entity = new NotifyLog();
        entity.setDataId(logDataId);
        entity.setNotifyType(NOTIFY_WARNING);
        entity.setBizDate(DateUtil.now());
        entity.setReceiverId(StrUtil.isBlank(receiverId) ? UNKNOWN_HRBP : receiverId);
        entity.setReceiverName(employee.getHrbpName());
        entity.setChannel("MAIL");
        entity.setContent(type.getDesc());
        entity.setStatus(NotifyStatusConst.DEAD);
        entity.setFailReason(truncateReason(reason, detail));
        entity.setSendTime(DateUtil.now());
        try {
            notifyLogService.record(entity);
        } catch (DuplicateKeyException ignored) {
            log.info("HRBP 告警失败日志已存在 dataId={}, type={}", logDataId, type.getCode());
        }
    }

    private String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() <= CONTENT_MAX_LENGTH ? text : text.substring(0, CONTENT_MAX_LENGTH);
    }

    private String truncateReason(String reason, String detail) {
        String text = StrUtil.isBlank(detail) ? reason : reason + "：" + detail;
        return text.length() <= REASON_MAX_LENGTH ? text : text.substring(0, REASON_MAX_LENGTH);
    }
}
