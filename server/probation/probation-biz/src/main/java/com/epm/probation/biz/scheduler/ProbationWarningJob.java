package com.epm.probation.biz.scheduler;

import com.epm.common.cache.utils.LockUtil;
import com.epm.probation.api.constant.JobTaskConst;
import com.epm.probation.api.dto.JobRunSummary;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.biz.domain.NoticeContentBuilder.WarningKind;
import com.epm.probation.biz.mapper.EmployeeMapper;
import com.epm.probation.biz.service.IJobLogService;
import com.epm.probation.biz.service.IProbationNoticeService;
import com.epm.probation.biz.service.IProbationNoticeService.NoticeOutcome;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 试用期到期预警任务（08:30）
 *
 * <p>两类预警：即将到期（剩余 7 天内）与已到期但流程未推进。邮件发给员工本人，
 * 同一天同一员工同一类型只发一封（通知日志唯一键兜底）；缺邮箱只记失败日志，
 * 便于治理主数据，不阻断其他员工。
 *
 * <p>与 08:00 催办区分：催办针对环节执行人（催他确认），预警针对员工本人（提醒转正节点）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProbationWarningJob {

    /**
     * 即将到期提前量
     */
    private static final int DUE_SOON_DAYS = 7;

    private static final int BATCH_SIZE = 300;

    private static final Duration LOCK_TTL = Duration.ofMinutes(30);

    private static final long INITIAL_CURSOR = 0L;

    private final EmployeeMapper employeeMapper;

    private final IProbationNoticeService noticeService;

    private final IJobLogService jobLogService;

    @XxlJob(JobTaskConst.PROBATION_WARNING)
    public void execute() {
        LocalDate bizDate = LocalDate.now();
        long jobStart = System.currentTimeMillis();
        int shardIndex = Math.max(XxlJobHelper.getShardIndex(), 0);
        int shardTotal = Math.max(XxlJobHelper.getShardTotal(), 1);
        String lockKey = JobTaskConst.lockKey(JobTaskConst.PROBATION_WARNING);
        if (!LockUtil.tryLock(lockKey, LOCK_TTL)) {
            String message = "任务锁被占用，本节点跳过。lockKey=" + lockKey;
            log.warn(message);
            XxlJobHelper.handleFail(message);
            return;
        }

        Counters counters = new Counters();
        try {
            scanDueSoon(shardIndex, shardTotal, counters);
            scanOverdue(shardIndex, shardTotal, counters);
        } catch (Exception e) {
            log.error("预警任务异常终止，发送{} 跳过{} 失败{}", counters.sent, counters.skipped, counters.failed, e);
            jobLogService.recordSummary(JobTaskConst.PROBATION_WARNING, bizDate,
                    new JobRunSummary(0, 0, 1, 0, 0, costOf(jobStart)));
            XxlJobHelper.handleFail("预警任务异常终止：" + e.getMessage());
            return;
        } finally {
            LockUtil.unlock(lockKey);
        }

        JobRunSummary summary = new JobRunSummary(
                counters.sent, counters.skipped, counters.failed, 0, 0, costOf(jobStart));
        jobLogService.recordSummary(JobTaskConst.PROBATION_WARNING, bizDate, summary);
        String message = "预警完成：发送 " + counters.sent + " 封，同天跳过 " + counters.skipped
                + " 封，失败 " + counters.failed + " 封";
        XxlJobHelper.log(message);
        if (counters.failed > 0) {
            XxlJobHelper.handleFail(message);
        } else {
            XxlJobHelper.handleSuccess(message);
        }
    }

    private void scanDueSoon(int shardIndex, int shardTotal, Counters counters) {
        long cursor = INITIAL_CURSOR;
        while (true) {
            List<Employee> batch = employeeMapper.selectDueSoonCandidates(
                    cursor, shardIndex, shardTotal, DUE_SOON_DAYS, BATCH_SIZE);
            if (batch.isEmpty()) {
                return;
            }
            for (Employee employee : batch) {
                cursor = Math.max(cursor, employee.getId());
                long remain = ChronoUnit.DAYS.between(LocalDate.now(), employee.getExpectedRegularDate());
                count(counters, noticeService.sendWarning(employee, WarningKind.DUE_SOON, remain));
            }
            if (batch.size() < BATCH_SIZE) {
                return;
            }
        }
    }

    private void scanOverdue(int shardIndex, int shardTotal, Counters counters) {
        long cursor = INITIAL_CURSOR;
        while (true) {
            List<Employee> batch = employeeMapper.selectOverdueCandidates(
                    cursor, shardIndex, shardTotal, BATCH_SIZE);
            if (batch.isEmpty()) {
                return;
            }
            for (Employee employee : batch) {
                cursor = Math.max(cursor, employee.getId());
                long overdue = Math.abs(ChronoUnit.DAYS.between(
                        LocalDate.now(), employee.getExpectedRegularDate()));
                count(counters, noticeService.sendWarning(employee, WarningKind.OVERDUE, overdue));
            }
            if (batch.size() < BATCH_SIZE) {
                return;
            }
        }
    }

    private void count(Counters counters, NoticeOutcome outcome) {
        if (outcome == NoticeOutcome.SENT) {
            counters.sent++;
        } else if (outcome == NoticeOutcome.SKIPPED) {
            counters.skipped++;
        } else {
            counters.failed++;
        }
    }

    private int costOf(long start) {
        return (int) Math.min(System.currentTimeMillis() - start, Integer.MAX_VALUE);
    }

    /**
     * 可变计数器，避免循环里反复装箱
     */
    private static final class Counters {
        private int sent;
        private int skipped;
        private int failed;
    }
}
