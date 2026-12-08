package com.epm.probation.biz.scheduler;

import com.epm.common.cache.utils.LockUtil;
import com.epm.probation.api.constant.JobTaskConst;
import com.epm.probation.api.dto.JobRunSummary;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.biz.mapper.EmployeeMapper;
import com.epm.probation.biz.service.IJobLogService;
import com.epm.probation.biz.service.IStandardEvaluationService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

/**
 * 转正标准状态与 AI 评估结果任务（03:00）
 *
 * <p>扫描试用中、流程状态三类的已匹配员工，逐条判定每条转正标准的达成状态，
 * 并据结论写 {@code ai_result}（全部达成→通过、任一未达成→不通过、无标准→不涉及）。
 * 计算不依赖 AI 评价配置开关【L-16】；模型总结是另一个任务的事。
 *
 * <p>前置：02:00 考核数据更新必须先成功，否则判出来的达成状态全是「未达成」【设计 4.11】。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StandardStatusJob {

    private static final int BATCH_SIZE = 200;
    private static final Duration LOCK_TTL = Duration.ofMinutes(180);
    private static final int MESSAGE_MAX_LENGTH = 480;
    private static final long INITIAL_CURSOR = 0L;

    private final EmployeeMapper employeeMapper;
    private final IStandardEvaluationService evaluationService;
    private final IJobLogService jobLogService;

    @XxlJob(JobTaskConst.STANDARD_STATUS)
    public void execute() {
        LocalDate bizDate = LocalDate.now();
        long jobStart = System.currentTimeMillis();
        int shardIndex = Math.max(XxlJobHelper.getShardIndex(), 0);
        int shardTotal = Math.max(XxlJobHelper.getShardTotal(), 1);
        String lockKey = JobTaskConst.lockKey(JobTaskConst.STANDARD_STATUS);
        if (!LockUtil.tryLock(lockKey, LOCK_TTL)) {
            String message = "任务锁被占用，本节点跳过。lockKey=" + lockKey;
            log.warn(message);
            XxlJobHelper.handleFail(message);
            return;
        }

        int success = 0;
        int fail = 0;
        try {
            if (!jobLogService.isSucceeded(JobTaskConst.METRIC_DATA_UPDATE, bizDate)) {
                String message = "02:00 考核数据更新未完成，跳过本次标准状态判定";
                log.warn(message);
                XxlJobHelper.handleFail(message);
                return;
            }
            long cursor = INITIAL_CURSOR;
            while (true) {
                List<Employee> batch = employeeMapper.selectStandardCandidates(
                        cursor, shardIndex, shardTotal, BATCH_SIZE);
                if (batch.isEmpty()) {
                    break;
                }
                for (Employee employee : batch) {
                    cursor = Math.max(cursor, employee.getId());
                    long itemStart = System.currentTimeMillis();
                    try {
                        evaluationService.evaluate(employee.getDataId());
                        success++;
                    } catch (Exception e) {
                        fail++;
                        jobLogService.recordFailure(JobTaskConst.STANDARD_STATUS, bizDate,
                                employee.getDataId(), brief(e), costOf(itemStart));
                        log.warn("标准状态判定失败 dataId={}", employee.getDataId(), e);
                    }
                }
                if (batch.size() < BATCH_SIZE) {
                    break;
                }
            }
        } catch (Exception e) {
            jobLogService.recordSummary(JobTaskConst.STANDARD_STATUS, bizDate,
                    new JobRunSummary(0, 0, fail, 0, 0, costOf(jobStart)));
            log.error("标准状态任务异常终止，成功{} 失败{}", success, fail, e);
            XxlJobHelper.handleFail(truncate("任务异常终止：" + brief(e)));
            return;
        } finally {
            LockUtil.unlock(lockKey);
        }

        JobRunSummary summary = new JobRunSummary(success, 0, fail, 0, 0, costOf(jobStart));
        jobLogService.recordSummary(JobTaskConst.STANDARD_STATUS, bizDate, summary);
        String message = summary.describe();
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
