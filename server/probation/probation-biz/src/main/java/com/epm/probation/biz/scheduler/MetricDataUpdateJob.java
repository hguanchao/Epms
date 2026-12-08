package com.epm.probation.biz.scheduler;

import com.epm.common.cache.utils.LockUtil;
import com.epm.probation.api.constant.JobTaskConst;
import com.epm.probation.api.dto.JobRunSummary;
import com.epm.probation.api.dto.VerifyOutcome;
import com.epm.probation.api.enums.VerifyStatusEnum;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.biz.mapper.EmployeeMapper;
import com.epm.probation.biz.service.IEmployeeVerificationService;
import com.epm.probation.biz.domain.HrbpAlertType;
import com.epm.probation.biz.service.IHrbpNoticeService;
import com.epm.probation.biz.service.IJobLogService;
import com.epm.probation.biz.service.IMetricDataUpdateService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

/**
 * 考核数据更新任务（02:00）
 *
 * <p>扫描试用中且流程状态 ∈ {待发起, 发起失败, 已删除} 的员工，按关键数据集合
 * 调外部适配器取数并批量覆盖写【需求 3.4(2)、设计 4.4】。每个员工批内失败只记明细，
 * 不中断整批；已有得分且被指标引用的数据由服务层按数据项冻结，这里不做特殊过滤。
 *
 * <p>设计 4.11 要求 03:00 检查本任务是否完成，因此本任务的汇总日志必须落库，
 * 哪怕一条数据都没更新（汇总行仍会写 success=0）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MetricDataUpdateJob {

    /**
     * 单批员工数，单员工关键数据约 15~25 项，100 人约 2000 行，服务层再按 500 行切
     */
    private static final int BATCH_SIZE = 100;

    /**
     * 锁有效期：任务预算 120min，留 3 倍余量
     */
    private static final Duration LOCK_TTL = Duration.ofMinutes(360);

    /**
     * XXL-Job 结果信息长度上限
     */
    private static final int MESSAGE_MAX_LENGTH = 480;

    /**
     * 游标起点：主键为雪花 ID，恒大于 0
     */
    private static final long INITIAL_CURSOR = 0L;

    private final EmployeeMapper employeeMapper;

    private final IMetricDataUpdateService metricDataUpdateService;

    private final IEmployeeVerificationService verificationService;

    private final IJobLogService jobLogService;

    private final IHrbpNoticeService hrbpNoticeService;

    /**
     * 任务入口
     */
    @XxlJob(JobTaskConst.METRIC_DATA_UPDATE)
    public void execute() {
        LocalDate bizDate = LocalDate.now();
        long jobStart = System.currentTimeMillis();
        int shardIndex = Math.max(XxlJobHelper.getShardIndex(), 0);
        int shardTotal = Math.max(XxlJobHelper.getShardTotal(), 1);
        String lockKey = JobTaskConst.lockKey(JobTaskConst.METRIC_DATA_UPDATE);

        if (!LockUtil.tryLock(lockKey, LOCK_TTL)) {
            String message = "任务锁被占用，本节点跳过。lockKey=" + lockKey;
            log.warn(message);
            XxlJobHelper.handleFail(message);
            return;
        }

        // success 在这里表示实际写入的数据行数，而不是员工数：一行对应一个考核数据项
        int success = 0;
        int fail = 0;
        int verified = 0;
        try {
            long cursor = INITIAL_CURSOR;
            while (true) {
                List<Employee> batch = employeeMapper.selectUpdateCandidates(
                        cursor, shardIndex, shardTotal, BATCH_SIZE);
                if (batch.isEmpty()) {
                    break;
                }
                for (Employee employee : batch) {
                    cursor = Math.max(cursor, employee.getId());
                    long itemStart = System.currentTimeMillis();
                    try {
                        success += metricDataUpdateService.update(List.of(employee));
                        // 校验日当天在取数之后校验：用刚更新的数据判定，否则会误报缺值【设计 4.5.1】
                        if (employee.getVerifyDate() != null
                                && employee.getVerifyDate().equals(bizDate)) {
                            VerifyOutcome outcome = verificationService.verify(employee.getDataId());
                            // 校验日当天出现异常：即时提醒 HRBP，不等 06:00 发起被阻断【设计 8.3 P1】
                            if (outcome != null && outcome.overall() == VerifyStatusEnum.ABNORMAL) {
                                hrbpNoticeService.alert(employee, HrbpAlertType.VERIFY_ABNORMAL,
                                        outcome.blockMessage());
                            }
                            verified++;
                        }
                    } catch (Exception e) {
                        fail++;
                        jobLogService.recordFailure(JobTaskConst.METRIC_DATA_UPDATE, bizDate,
                                employee.getDataId(), brief(e), costOf(itemStart));
                        log.warn("考核数据更新失败 dataId={}", employee.getDataId(), e);
                    }
                }
                if (batch.size() < BATCH_SIZE) {
                    break;
                }
            }
        } catch (Exception e) {
            long cost = System.currentTimeMillis() - jobStart;
            jobLogService.recordSummary(JobTaskConst.METRIC_DATA_UPDATE, bizDate,
                    new JobRunSummary(success, 0, fail, 0, 0, cost));
            log.error("考核数据更新任务异常终止，写入{} 行 失败{} 人", success, fail, e);
            XxlJobHelper.handleFail(truncate("任务异常终止：" + brief(e)));
            return;
        } finally {
            LockUtil.unlock(lockKey);
        }

        JobRunSummary summary = new JobRunSummary(success, 0, fail, 0, 0,
                System.currentTimeMillis() - jobStart);
        jobLogService.recordSummary(JobTaskConst.METRIC_DATA_UPDATE, bizDate, summary);
        String message = summary.describe() + "，当日校验 " + verified + " 人";
        XxlJobHelper.log(message);
        log.info("考核数据更新完成 {}", message);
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
