package com.epm.probation.biz.scheduler;

import com.epm.common.cache.utils.LockUtil;
import com.epm.probation.api.constant.JobTaskConst;
import com.epm.probation.api.dto.FlowLaunchResult;
import com.epm.probation.api.dto.JobRunSummary;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.biz.mapper.EmployeeMapper;
import com.epm.probation.biz.service.IEmployeeLaunchService;
import com.epm.probation.biz.service.IJobLogService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

/**
 * 转正自动发起任务（06:00）
 *
 * <p>前置：03:00 标准状态任务须完成。未完成时不是整体跳过，而是只处理已出分员工
 * 【设计 4.11】——已出分说明汇算链路走完，标准结论对发起不是必需；
 * 未出分的员工若强行发起会用空分数，故留到人工处理。
 *
 * <p>单条失败隔离并写明细：一个员工的方案配置错误不能挡住当天其余员工。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmployeeLaunchJob {

    private static final int BATCH_SIZE = 200;
    private static final Duration LOCK_TTL = Duration.ofMinutes(180);
    private static final int MESSAGE_MAX_LENGTH = 480;
    private static final long INITIAL_CURSOR = 0L;

    private final EmployeeMapper employeeMapper;
    private final IEmployeeLaunchService launchService;
    private final IJobLogService jobLogService;

    @XxlJob(JobTaskConst.EMPLOYEE_LAUNCH)
    public void execute() {
        LocalDate bizDate = LocalDate.now();
        long jobStart = System.currentTimeMillis();
        int shardIndex = Math.max(XxlJobHelper.getShardIndex(), 0);
        int shardTotal = Math.max(XxlJobHelper.getShardTotal(), 1);
        String lockKey = JobTaskConst.lockKey(JobTaskConst.EMPLOYEE_LAUNCH);
        if (!LockUtil.tryLock(lockKey, LOCK_TTL)) {
            String message = "任务锁被占用，本节点跳过。lockKey=" + lockKey;
            log.warn(message);
            XxlJobHelper.handleFail(message);
            return;
        }

        int success = 0;
        int fail = 0;
        int skipped = 0;
        boolean scoredOnly = false;
        try {
            scoredOnly = !jobLogService.isSucceeded(JobTaskConst.STANDARD_STATUS, bizDate);
            if (scoredOnly) {
                log.warn("03:00 标准状态任务未完成，本次只处理已出分员工");
            }
            long cursor = INITIAL_CURSOR;
            while (true) {
                List<Employee> batch = employeeMapper.selectLaunchCandidates(
                        cursor, shardIndex, shardTotal, BATCH_SIZE, scoredOnly);
                if (batch.isEmpty()) {
                    break;
                }
                for (Employee employee : batch) {
                    cursor = Math.max(cursor, employee.getId());
                    long itemStart = System.currentTimeMillis();
                    try {
                        FlowLaunchResult result = launchService.launch(employee.getDataId(), false);
                        if (result == null || !result.success()) {
                            skipped++;
                        } else {
                            success++;
                        }
                    } catch (Exception e) {
                        fail++;
                        jobLogService.recordFailure(JobTaskConst.EMPLOYEE_LAUNCH, bizDate,
                                employee.getDataId(), brief(e), costOf(itemStart));
                        log.warn("转正自动发起失败 dataId={}", employee.getDataId(), e);
                    }
                }
                if (batch.size() < BATCH_SIZE) {
                    break;
                }
            }
        } catch (Exception e) {
            jobLogService.recordSummary(JobTaskConst.EMPLOYEE_LAUNCH, bizDate,
                    new JobRunSummary(0, skipped, fail, 0, 0, costOf(jobStart)));
            log.error("转正发起任务异常终止，成功{} 跳过{} 失败{}", success, skipped, fail, e);
            XxlJobHelper.handleFail(truncate("任务异常终止：" + brief(e)));
            return;
        } finally {
            LockUtil.unlock(lockKey);
        }

        JobRunSummary summary = new JobRunSummary(success, skipped, fail, 0, 0, costOf(jobStart));
        jobLogService.recordSummary(JobTaskConst.EMPLOYEE_LAUNCH, bizDate, summary);
        String message = summary.describe() + (scoredOnly ? "（03:00 未完成，仅处理已出分员工）" : "");
        XxlJobHelper.log(message);
        if (summary.hasFailure()) {
            XxlJobHelper.handleFail(message);
        } else {
            XxlJobHelper.handleSuccess(message);
        }
    }

    private int costOf(long start) {
        return (int) Math.min(System.currentTimeMillis() - start, Integer.MAX_VALUE);
    }

    private String brief(Throwable e) {
        String message = e.getMessage();
        return truncate(e.getClass().getSimpleName() + (message == null ? "" : ": " + message));
    }

    private String truncate(String text) {
        return text.length() <= MESSAGE_MAX_LENGTH ? text : text.substring(0, MESSAGE_MAX_LENGTH);
    }
}
