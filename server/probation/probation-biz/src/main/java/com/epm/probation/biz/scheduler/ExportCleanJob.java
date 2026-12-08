package com.epm.probation.biz.scheduler;

import com.epm.common.cache.utils.LockUtil;
import com.epm.probation.api.constant.JobTaskConst;
import com.epm.probation.api.dto.JobRunSummary;
import com.epm.probation.biz.service.IExportService;
import com.epm.probation.biz.service.IJobLogService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;

/**
 * 导出文件过期清理任务（每小时）
 *
 * <p>下载时已按 expire_time 判过期，本任务负责真正删除磁盘文件并推进任务状态，
 * 避免本地存储无限累积。删除失败仍推进状态——否则同一批坏文件会天天被扫出来。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExportCleanJob {

    private static final int BATCH_SIZE = 200;

    private static final Duration LOCK_TTL = Duration.ofMinutes(20);

    private final IExportService exportService;

    private final IJobLogService jobLogService;

    @XxlJob(JobTaskConst.EXPORT_CLEAN)
    public void execute() {
        LocalDate bizDate = LocalDate.now();
        long jobStart = System.currentTimeMillis();
        String lockKey = JobTaskConst.lockKey(JobTaskConst.EXPORT_CLEAN);
        if (!LockUtil.tryLock(lockKey, LOCK_TTL)) {
            String message = "任务锁被占用，本节点跳过。lockKey=" + lockKey;
            log.warn(message);
            XxlJobHelper.handleFail(message);
            return;
        }

        int cleaned = 0;
        try {
            while (true) {
                int batch = exportService.cleanExpired(BATCH_SIZE);
                cleaned += batch;
                if (batch < BATCH_SIZE) {
                    break;
                }
            }
        } catch (Exception e) {
            log.error("导出清理任务异常终止，已清理{}", cleaned, e);
            jobLogService.recordSummary(JobTaskConst.EXPORT_CLEAN, bizDate,
                    new JobRunSummary(0, 0, 1, 0, 0, costOf(jobStart)));
            XxlJobHelper.handleFail("导出清理任务异常终止：" + e.getMessage());
            return;
        } finally {
            LockUtil.unlock(lockKey);
        }

        JobRunSummary summary = new JobRunSummary(cleaned, 0, 0, 0, 0, costOf(jobStart));
        jobLogService.recordSummary(JobTaskConst.EXPORT_CLEAN, bizDate, summary);
        String message = "导出清理完成：删除过期文件 " + cleaned + " 个";
        XxlJobHelper.log(message);
        XxlJobHelper.handleSuccess(message);
    }

    private int costOf(long start) {
        return (int) Math.min(System.currentTimeMillis() - start, Integer.MAX_VALUE);
    }
}
