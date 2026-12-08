package com.epm.probation.biz.scheduler;

import com.epm.common.cache.utils.LockUtil;
import com.epm.probation.api.constant.JobTaskConst;
import com.epm.probation.api.dto.JobRunSummary;
import com.epm.probation.api.dto.ScoreCandidate;
import com.epm.probation.api.enums.CalcSourceEnum;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.service.IAssessmentService;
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
 * 汇算补算任务（03:00）
 *
 * <p>结果确认完成时已同步汇算一次；这里只补「环节完成了但没出分」的漏网数据
 * （例如当时的配置或考核数据还没就绪）。任务本身幂等：有分数后自然不再命中扫描条件。
 *
 * <p>锁、分片、游标三条约束与 00:00 任务一致；单条失败只记明细并继续，
 * 批次末尾按失败数决定 handleFail，让调度中心告警暴露脏数据。
 *
 * <p>设计 4.11 要求 02:00 考核数据更新完成后才允许跑本任务：执行前检查当日汇总日志，
 * 未完成直接 handleFail 跳过，避免读到半新半旧的考核数据。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AssessmentCalcJob {

    /**
     * 单批条数
     */
    private static final int BATCH_SIZE = 200;

    /**
     * 锁有效期：任务预算 60min，留 3 倍余量
     */
    private static final Duration LOCK_TTL = Duration.ofMinutes(180);

    /**
     * XXL-Job 结果信息长度上限
     */
    private static final int MESSAGE_MAX_LENGTH = 480;

    /**
     * 游标起点：主键为雪花 ID，恒大于 0
     */
    private static final long INITIAL_CURSOR = 0L;

    private final EmpNodeMapper empNodeMapper;

    private final IAssessmentService assessmentService;

    private final IJobLogService jobLogService;

    /**
     * 任务入口
     */
    @XxlJob(JobTaskConst.ASSESSMENT_CALC)
    public void execute() {
        LocalDate bizDate = LocalDate.now();
        long jobStart = System.currentTimeMillis();
        int shardIndex = Math.max(XxlJobHelper.getShardIndex(), 0);
        int shardTotal = Math.max(XxlJobHelper.getShardTotal(), 1);
        String lockKey = JobTaskConst.lockKey(JobTaskConst.ASSESSMENT_CALC);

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
                String message = "02:00 考核数据更新未完成，跳过本次汇算补算";
                log.warn(message);
                XxlJobHelper.handleFail(message);
                return;
            }
            long cursor = INITIAL_CURSOR;
            while (true) {
                List<ScoreCandidate> batch = empNodeMapper.selectScoreCandidates(
                        cursor, shardIndex, shardTotal, BATCH_SIZE);
                if (batch.isEmpty()) {
                    break;
                }
                for (ScoreCandidate candidate : batch) {
                    // 先推进游标：失败的条目不能让下一批反复取到同一页
                    cursor = Math.max(cursor, candidate.id());
                    long itemStart = System.currentTimeMillis();
                    try {
                        assessmentService.calculate(candidate.dataId(), CalcSourceEnum.SCHEDULED.getCode());
                        success++;
                    } catch (Exception e) {
                        fail++;
                        jobLogService.recordFailure(JobTaskConst.ASSESSMENT_CALC, bizDate,
                                candidate.dataId(), brief(e), costOf(itemStart));
                        log.warn("汇算补算失败 dataId={}", candidate.dataId(), e);
                    }
                }
                if (batch.size() < BATCH_SIZE) {
                    break;
                }
            }
        } catch (Exception e) {
            long cost = System.currentTimeMillis() - jobStart;
            jobLogService.recordSummary(JobTaskConst.ASSESSMENT_CALC, bizDate,
                    new JobRunSummary(success, 0, fail, 0, 0, cost));
            log.error("汇算补算任务异常终止，成功{} 失败{}", success, fail, e);
            XxlJobHelper.handleFail(truncate("任务异常终止：" + brief(e)));
            return;
        } finally {
            LockUtil.unlock(lockKey);
        }

        JobRunSummary summary = new JobRunSummary(success, 0, fail, 0, 0,
                System.currentTimeMillis() - jobStart);
        jobLogService.recordSummary(JobTaskConst.ASSESSMENT_CALC, bizDate, summary);
        String message = summary.describe();
        XxlJobHelper.log(message);
        log.info("汇算补算完成 {}", message);
        if (summary.hasFailure()) {
            XxlJobHelper.handleFail(message);
        } else {
            XxlJobHelper.handleSuccess(message);
        }
    }

    /**
     * 计算单条耗时
     *
     * @param start 起始毫秒
     * @return 耗时毫秒
     */
    private int costOf(long start) {
        return (int) Math.min(System.currentTimeMillis() - start, Integer.MAX_VALUE);
    }

    /**
     * 压缩异常信息
     *
     * @param e 异常
     * @return 类名 + 消息
     */
    private String brief(Throwable e) {
        String message = e.getMessage();
        return truncate(e.getClass().getSimpleName() + (message == null ? "" : ": " + message));
    }

    /**
     * 按结果信息长度截断
     *
     * @param text 原始文本
     * @return 截断后的文本
     */
    private String truncate(String text) {
        return text.length() <= MESSAGE_MAX_LENGTH ? text : text.substring(0, MESSAGE_MAX_LENGTH);
    }
}
