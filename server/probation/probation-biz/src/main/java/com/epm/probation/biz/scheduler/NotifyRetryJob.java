package com.epm.probation.biz.scheduler;

import com.epm.common.cache.utils.LockUtil;
import com.epm.probation.api.constant.JobTaskConst;
import com.epm.probation.api.dto.JobRunSummary;
import com.epm.probation.api.entity.NotifyLog;
import com.epm.probation.biz.adapter.NotifyResult;
import com.epm.probation.biz.config.NotifyProperties;
import com.epm.probation.biz.service.INotifyDispatcher;
import com.epm.probation.biz.service.INotifyLogService;
import com.epm.probation.biz.service.IJobLogService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * 通知补偿任务（每 5 分钟）
 *
 * <p>扫本地消息表中「待投递/失败待重试」且到达退避时间的记录重投，
 * 覆盖三类丢失窗口：业务成功但未投出、MQ 投递失败、消费者发送失败。
 * 指数退避 1/2/4 分钟，超过上限置死信（status=3）等人工重投。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotifyRetryJob {

    private static final int BATCH_SIZE = 500;

    private static final Duration LOCK_TTL = Duration.ofMinutes(10);

    private final INotifyLogService notifyLogService;

    private final INotifyDispatcher dispatcher;

    private final NotifyProperties properties;

    private final IJobLogService jobLogService;

    @XxlJob(JobTaskConst.NOTIFY_RETRY)
    public void execute() {
        LocalDate bizDate = LocalDate.now();
        long jobStart = System.currentTimeMillis();
        String lockKey = JobTaskConst.lockKey(JobTaskConst.NOTIFY_RETRY);
        if (!LockUtil.tryLock(lockKey, LOCK_TTL)) {
            String message = "任务锁被占用，本节点跳过。lockKey=" + lockKey;
            log.warn(message);
            XxlJobHelper.handleFail(message);
            return;
        }

        int success = 0;
        int fail = 0;
        try {
            List<NotifyLog> retryable = notifyLogService.listRetryable(
                    new Date(), properties.getMaxRetry(), BATCH_SIZE);
            for (NotifyLog entry : retryable) {
                NotifyResult result = dispatcher.redispatch(entry);
                if (result.success()) {
                    success++;
                } else {
                    fail++;
                }
            }
        } catch (Exception e) {
            log.error("通知补偿任务异常终止，成功{} 失败{}", success, fail, e);
            jobLogService.recordSummary(JobTaskConst.NOTIFY_RETRY, bizDate,
                    new JobRunSummary(0, 0, 1, 0, 0, costOf(jobStart)));
            XxlJobHelper.handleFail("通知补偿任务异常终止：" + e.getMessage());
            return;
        } finally {
            LockUtil.unlock(lockKey);
        }

        JobRunSummary summary = new JobRunSummary(success, 0, fail, 0, 0, costOf(jobStart));
        jobLogService.recordSummary(JobTaskConst.NOTIFY_RETRY, bizDate, summary);
        String message = "通知补偿完成：重投成功 " + success + " 条，失败 " + fail + " 条";
        XxlJobHelper.log(message);
        if (fail > 0) {
            XxlJobHelper.handleFail(message);
        } else {
            XxlJobHelper.handleSuccess(message);
        }
    }

    private int costOf(long start) {
        return (int) Math.min(System.currentTimeMillis() - start, Integer.MAX_VALUE);
    }
}
