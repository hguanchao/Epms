package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.epm.common.core.utils.DateUtil;
import com.epm.probation.api.dto.JobRunSummary;
import com.epm.probation.api.entity.JobLog;
import com.epm.probation.api.enums.JobLogStatusEnum;
import com.epm.probation.biz.mapper.JobLogMapper;
import com.epm.probation.biz.service.IJobLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Date;

/**
 * 任务执行日志服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JobLogServiceImpl implements IJobLogService {

    /**
     * {@code ep_job_log.fail_reason} 为 varchar(500)，留 10 字符余量避免边界截断
     */
    private static final int REASON_MAX_LENGTH = 490;

    /**
     * 批次汇总行的 data_id 占位值，与唯一键配合表达「这一行是任务级」
     */
    private static final String BATCH_DATA_ID = "";

    private final JobLogMapper jobLogMapper;

    @Override
    public void recordFailure(String taskCode, LocalDate bizDate, String dataId, String reason, int costMs) {
        Date endTime = DateUtil.now();
        JobLog jobLog = new JobLog();
        jobLog.setId(IdWorker.getId());
        jobLog.setTaskCode(taskCode);
        jobLog.setBizDate(bizDate);
        jobLog.setDataId(dataId);
        jobLog.setStatus(JobLogStatusEnum.FAILED.getCode());
        jobLog.setFailReason(truncate(reason));
        jobLog.setCostMs(costMs);
        jobLog.setStartTime(DateUtil.date(endTime.getTime() - costMs));
        jobLog.setEndTime(endTime);
        save(jobLog);
    }

    @Override
    public void recordSummary(String taskCode, LocalDate bizDate, JobRunSummary summary) {
        Date endTime = DateUtil.now();
        JobLog jobLog = new JobLog();
        jobLog.setId(IdWorker.getId());
        jobLog.setTaskCode(taskCode);
        jobLog.setBizDate(bizDate);
        jobLog.setDataId(BATCH_DATA_ID);
        jobLog.setStatus(summary.hasFailure()
                ? JobLogStatusEnum.FAILED.getCode()
                : JobLogStatusEnum.SUCCESS.getCode());
        jobLog.setFailReason(truncate(summary.describe()));
        jobLog.setCostMs((int) Math.min(summary.costMs(), Integer.MAX_VALUE));
        jobLog.setStartTime(DateUtil.date(endTime.getTime() - summary.costMs()));
        jobLog.setEndTime(endTime);
        save(jobLog);
    }

    @Override
    public boolean isSucceeded(String taskCode, LocalDate bizDate) {
        return jobLogMapper.countSucceeded(taskCode, bizDate) > 0;
    }

    /**
     * 写库并吞掉异常
     *
     * <p>日志是观测手段，写失败只降级为应用日志，不能让已经成功处理的业务数据回滚。
     *
     * @param jobLog 日志记录
     */
    private void save(JobLog jobLog) {
        try {
            jobLogMapper.upsert(jobLog);
        } catch (Exception e) {
            log.error("任务日志写入失败 task={} dataId={} reason={}",
                    jobLog.getTaskCode(), jobLog.getDataId(), jobLog.getFailReason(), e);
        }
    }

    /**
     * 按列宽截断
     *
     * @param text 原始文本
     * @return 不超过列宽的文本
     */
    private String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() <= REASON_MAX_LENGTH ? text : text.substring(0, REASON_MAX_LENGTH);
    }
}
