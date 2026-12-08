package com.epm.probation.biz.scheduler;

import com.epm.common.cache.utils.LockUtil;
import com.epm.probation.api.constant.JobTaskConst;
import com.epm.probation.api.dto.JobRunSummary;
import com.epm.probation.api.dto.UrgeJobSummary;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.service.IEmployeeUrgeService;
import com.epm.probation.biz.service.IJobLogService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 事项催办任务（08:00）
 *
 * <p>扫描试用中、流程状态三类员工的进行中/已超期环节，按执行人汇总发送。
 * 与管理端手动催办的差异：受「同天同一接收人对同一员工只催一次」限制
 * （通知日志唯一键去重），避免每天重复轰炸。
 *
 * <p>分片键取节点主键取模；幂等键 (task, biz_date, receiver_id, data_id)
 * 【设计 4.11】；单接收人失败只计失败数，不中断整批。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UrgeJob {

    /**
     * 单批候选员工数
     */
    private static final int BATCH_SIZE = 500;

    private static final Duration LOCK_TTL = Duration.ofMinutes(20);

    private static final String INITIAL_CURSOR = "";

    private final EmpNodeMapper nodeMapper;

    private final IEmployeeUrgeService urgeService;

    private final IJobLogService jobLogService;

    @XxlJob(JobTaskConst.URGE)
    public void execute() {
        LocalDate bizDate = LocalDate.now();
        long jobStart = System.currentTimeMillis();
        int shardIndex = Math.max(XxlJobHelper.getShardIndex(), 0);
        int shardTotal = Math.max(XxlJobHelper.getShardTotal(), 1);
        String lockKey = JobTaskConst.lockKey(JobTaskConst.URGE);
        if (!LockUtil.tryLock(lockKey, LOCK_TTL)) {
            String message = "任务锁被占用，本节点跳过。lockKey=" + lockKey;
            log.warn(message);
            XxlJobHelper.handleFail(message);
            return;
        }

        int sent = 0;
        int skipped = 0;
        int failed = 0;
        int nodeCount = 0;
        try {
            String cursor = INITIAL_CURSOR;
            List<String> pending = new ArrayList<>();
            while (true) {
                List<String> batch = nodeMapper.selectUrgeDataIds(
                        cursor, shardIndex, shardTotal, BATCH_SIZE);
                if (batch.isEmpty()) {
                    break;
                }
                pending.addAll(batch);
                cursor = batch.get(batch.size() - 1);
                if (pending.size() >= BATCH_SIZE) {
                    UrgeJobSummary summary = flush(pending);
                    sent += summary.getSent();
                    skipped += summary.getSkipped();
                    failed += summary.getFailed();
                    nodeCount += summary.getNodeCount();
                }
            }
            if (!pending.isEmpty()) {
                UrgeJobSummary summary = flush(pending);
                sent += summary.getSent();
                skipped += summary.getSkipped();
                failed += summary.getFailed();
                nodeCount += summary.getNodeCount();
            }
        } catch (Exception e) {
            log.error("催办任务异常终止，已发送{} 跳过{} 失败{}", sent, skipped, failed, e);
            jobLogService.recordSummary(JobTaskConst.URGE, bizDate,
                    new JobRunSummary(0, 0, 1, 0, 0, costOf(jobStart)));
            XxlJobHelper.handleFail("催办任务异常终止：" + e.getMessage());
            return;
        } finally {
            LockUtil.unlock(lockKey);
        }

        JobRunSummary summary = new JobRunSummary(sent, skipped, failed, 0, 0, costOf(jobStart));
        jobLogService.recordSummary(JobTaskConst.URGE, bizDate, summary);
        String message = "催办完成：发送 " + sent + " 人，同天跳过 " + skipped
                + " 人，失败 " + failed + " 人，覆盖环节 " + nodeCount + " 项";
        XxlJobHelper.log(message);
        if (failed > 0) {
            XxlJobHelper.handleFail(message);
        } else {
            XxlJobHelper.handleSuccess(message);
        }
    }

    private UrgeJobSummary flush(List<String> pending) {
        UrgeJobSummary summary = urgeService.urgeScheduled(pending);
        pending.clear();
        return summary;
    }

    private int costOf(long start) {
        return (int) Math.min(System.currentTimeMillis() - start, Integer.MAX_VALUE);
    }
}
