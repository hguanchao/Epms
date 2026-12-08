package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.constant.NotifyStatusConst;
import com.epm.probation.api.dto.notify.NotifyMessage;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.NotifyLog;
import com.epm.probation.biz.domain.NoticeContentBuilder;
import com.epm.probation.biz.domain.NoticeContentBuilder.NoticeMail;
import com.epm.probation.biz.domain.NoticeContentBuilder.WarningKind;
import com.epm.probation.biz.mapper.NotifyLogMapper;
import com.epm.probation.biz.service.INotifyDispatcher;
import com.epm.probation.biz.service.INotifyLogService;
import com.epm.probation.biz.service.IProbationNoticeService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * 试用期邮件通知实现
 *
 * <p>投递走本地消息表（先记账后投递），发送失败由补偿任务重投；
 * 缺邮箱属于永久失败，直接置死信，不留待补偿空转。
 */
@Slf4j
@AllArgsConstructor
@Service
public class ProbationNoticeServiceImpl implements IProbationNoticeService {

    private static final int NOTIFY_WARNING = 2;

    private static final int NOTIFY_CONGRATULATION = 3;

    private static final String CHANNEL_MAIL = "MAIL";

    private static final String WARNING_DATA_SUFFIX = "#WARN_";

    private final INotifyDispatcher dispatcher;

    private final INotifyLogService notifyLogService;

    private final NotifyLogMapper notifyLogMapper;

    @Override
    public void sendCongratulation(Employee employee) {
        if (employee == null) {
            return;
        }
        Long succeeded = notifyLogMapper.selectCount(Wrappers.<NotifyLog>lambdaQuery()
                .eq(NotifyLog::getDataId, employee.getDataId())
                .eq(NotifyLog::getNotifyType, NOTIFY_CONGRATULATION)
                .eq(NotifyLog::getStatus, NotifyStatusConst.SUCCESS));
        if (succeeded != null && succeeded > 0) {
            log.info("祝贺信已发送过，跳过 dataId={}", employee.getDataId());
            return;
        }
        LocalDate passDate = employee.getExpectedRegularDate() == null
                ? LocalDate.now() : employee.getExpectedRegularDate();
        NoticeMail mail = NoticeContentBuilder.congratulation(employee, passDate);
        deliver(employee, employee.getDataId(), NOTIFY_CONGRATULATION, mail);
    }

    @Override
    public NoticeOutcome sendWarning(Employee employee, WarningKind kind, long remainDays) {
        if (employee == null) {
            return NoticeOutcome.SKIPPED;
        }
        String dataId = employee.getDataId() + WARNING_DATA_SUFFIX + kind.getCode();
        Long today = notifyLogMapper.selectCount(Wrappers.<NotifyLog>lambdaQuery()
                .eq(NotifyLog::getDataId, dataId)
                .eq(NotifyLog::getNotifyType, NOTIFY_WARNING)
                .apply("biz_date = CURDATE()"));
        if (today != null && today > 0) {
            return NoticeOutcome.SKIPPED;
        }
        NoticeMail mail = NoticeContentBuilder.warning(employee, kind, remainDays);
        return deliver(employee, dataId, NOTIFY_WARNING, mail)
                ? NoticeOutcome.SENT : NoticeOutcome.FAILED;
    }

    /**
     * 记账并投递
     *
     * @return 是否投递成功
     */
    private boolean deliver(Employee employee, String logDataId, int notifyType, NoticeMail mail) {
        if (StrUtil.isBlank(employee.getEmail())) {
            writeDeadLog(employee, logDataId, notifyType, mail, "未维护邮箱");
            return false;
        }
        NotifyMessage message = NotifyMessage.mail(employee.getEmpId(), employee.getEmpName(),
                employee.getEmail(), mail.subject(), mail.html());
        try {
            return dispatcher.dispatch(
                    buildLog(employee, logDataId, notifyType, mail), message).success();
        } catch (DuplicateKeyException ignored) {
            // 并发触发同一通知：唯一键兜底，视为已处理
            log.warn("通知日志唯一键冲突，跳过 dataId={}, type={}", logDataId, notifyType);
            return false;
        }
    }

    private NotifyLog buildLog(Employee employee, String logDataId, int notifyType, NoticeMail mail) {
        NotifyLog entity = new NotifyLog();
        entity.setDataId(logDataId);
        entity.setNotifyType(notifyType);
        entity.setBizDate(DateUtil.now());
        entity.setReceiverId(employee.getEmpId());
        entity.setReceiverName(employee.getEmpName());
        entity.setChannel(CHANNEL_MAIL);
        entity.setContent(mail.subject());
        entity.setSendTime(DateUtil.now());
        return entity;
    }

    private void writeDeadLog(Employee employee, String logDataId, int notifyType,
                              NoticeMail mail, String reason) {
        NotifyLog entity = buildLog(employee, logDataId, notifyType, mail);
        entity.setStatus(NotifyStatusConst.DEAD);
        entity.setFailReason(reason);
        try {
            notifyLogService.record(entity);
        } catch (DuplicateKeyException ignored) {
            log.info("通知失败日志已存在，跳过 dataId={}, type={}", logDataId, notifyType);
        }
    }

    /**
     * 计算剩余天数，负数表示已过期天数
     *
     * @param expectedDate 预计转正日期
     * @return 天数差
     */
    public static long remainDays(LocalDate expectedDate) {
        return ChronoUnit.DAYS.between(LocalDate.now(), expectedDate);
    }
}
