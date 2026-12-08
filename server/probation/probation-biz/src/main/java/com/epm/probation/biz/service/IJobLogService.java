package com.epm.probation.biz.service;

import com.epm.probation.api.dto.JobRunSummary;

import java.time.LocalDate;

/**
 * 任务执行日志服务
 *
 * <p>日志写入失败绝不能影响主流程：任务已经改完数据，日志只是观测手段，
 * 因为写日志失败而回滚业务，是把可观测性问题放大成数据问题。
 */
public interface IJobLogService {

    /**
     * 记录单条失败
     *
     * <p>只记失败，成功不落库：1 万员工每天两条环节，成功也记会日均 2 万行，
     * 而对排障没有增量信息。成功与否由批次汇总行回答。
     *
     * @param taskCode 任务编码
     * @param bizDate  业务日期
     * @param dataId   数据ID
     * @param reason   失败原因，超长会截断
     * @param costMs   本条耗时 ms
     */
    void recordFailure(String taskCode, LocalDate bizDate, String dataId, String reason, int costMs);

    /**
     * 记录批次汇总
     *
     * <p>{@code data_id} 写空串，靠唯一键 {@code (task_code, biz_date, data_id)}
     * 保证同一任务当天只有一行，重跑覆盖。
     *
     * @param taskCode 任务编码
     * @param bizDate  业务日期
     * @param summary  执行汇总
     */
    void recordSummary(String taskCode, LocalDate bizDate, JobRunSummary summary);

    /**
     * 某任务当日是否已有成功的汇总记录
     *
     * <p>用于任务间前后置校验（如 03:00 汇算要求 02:00 数据更新已完成），
     * 避免并发读到半新半旧的数据。
     *
     * @param taskCode 任务编码
     * @param bizDate  业务日期
     * @return 是否成功完成
     */
    boolean isSucceeded(String taskCode, LocalDate bizDate);
}
