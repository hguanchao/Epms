package com.epm.probation.biz.scheduler;

import com.epm.common.cache.utils.LockUtil;
import com.epm.probation.api.constant.JobTaskConst;
import com.epm.probation.api.dto.JobRunSummary;
import com.epm.probation.api.dto.NodeDueCandidate;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.service.IJobLogService;
import com.epm.probation.biz.service.INodeAutoConfirmService;
import com.epm.probation.biz.service.INodeService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

/**
 * 环节超期自动确认任务（每日 00:00）
 *
 * <p>口径：员工试用中 + 流程状态 ∈ {待发起, 发起失败, 已删除}，环节未终态且
 * {@code end_date <= 今天}，逐条置「已完成 + 自动」【需求 3.5、设计 4.3.4】。
 *
 * <p>同一批次还负责两件「按日推进」的事：过了截止日仍未完成的置「已超期」，
 * 到了开始时间且前置满足的「待开始」置「进行中」。三件事共用同一把锁与同一套分片，
 * 避免拆成三个任务后各自抢锁、互相看到半成品状态。
 *
 * <p>四条实现约束：
 * <ol>
 *   <li><b>先抢锁再干活</b>：调度中心可能重复下发，锁键 {@code job:nodeAutoConfirm}，
 *       抢不到直接返回失败，不静默跳过——静默跳过会让人误以为任务跑过了；</li>
 *   <li><b>游标分页而非 offset</b>：更新不成功的行仍是候选，offset 会反复取到同一批，形成死循环；</li>
 *   <li><b>单条独立事务</b>：一个员工的脏数据不能回滚整批已确认的结果；</li>
 *   <li><b>自动确认不写流程记录</b>：{@code ep_node_record} 只记人工动作【设计 4.3.2】。</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NodeAutoConfirmJob {

    /**
     * 单批条数：200 条约占 30KB 结果集，兼顾网络往返与单批失败的回滚范围
     */
    private static final int BATCH_SIZE = 200;

    /**
     * 锁有效期：任务预算 10 分钟【设计 4.11】，留 3 倍余量防止长尾批次锁提前释放
     */
    private static final Duration LOCK_TTL = Duration.ofMinutes(30);

    /**
     * XXL-Job 结果信息长度有限，失败原因按此截断
     */
    private static final int MESSAGE_MAX_LENGTH = 480;

    /**
     * 首个分片序号与最小分片总数：手工触发时 XXL-Job 不注入分片上下文，
     * {@code getShardIndex()} 可能返回 -1，此时按单分片处理
     */
    private static final int DEFAULT_SHARD_INDEX = 0;

    private static final int MIN_SHARD_TOTAL = 1;

    /**
     * 游标起始值：主键为雪花 ID，恒大于 0
     */
    private static final long INITIAL_CURSOR = 0L;

    private final EmpNodeMapper empNodeMapper;

    private final INodeAutoConfirmService nodeAutoConfirmService;

    private final INodeService nodeService;

    private final IJobLogService jobLogService;

    /**
     * 任务入口
     */
    @XxlJob(JobTaskConst.NODE_AUTO_CONFIRM)
    public void execute() {
        LocalDate bizDate = LocalDate.now();
        long jobStart = System.currentTimeMillis();
        // 手工触发时 XXL-Job 不给分片上下文，getShardIndex 可能为 -1，统一归到第 0 片
        int shardIndex = Math.max(XxlJobHelper.getShardIndex(), DEFAULT_SHARD_INDEX);
        int shardTotal = Math.max(XxlJobHelper.getShardTotal(), MIN_SHARD_TOTAL);
        String lockKey = JobTaskConst.lockKey(JobTaskConst.NODE_AUTO_CONFIRM);

        if (!LockUtil.tryLock(lockKey, LOCK_TTL)) {
            String message = "任务锁被占用，本节点跳过。lockKey=" + lockKey;
            log.warn(message);
            XxlJobHelper.handleFail(message);
            return;
        }

        int success = 0;
        int skip = 0;
        int fail = 0;
        int overdue;
        int started;
        try {
            long cursor = INITIAL_CURSOR;
            while (true) {
                List<NodeDueCandidate> batch = empNodeMapper.selectDueCandidates(
                        cursor, shardIndex, shardTotal, BATCH_SIZE);
                if (batch.isEmpty()) {
                    break;
                }
                for (NodeDueCandidate candidate : batch) {
                    // 先推进游标：即使本条处理失败，也不会在下一批被重新取出而空转
                    cursor = Math.max(cursor, candidate.getId());
                    long itemStart = System.currentTimeMillis();
                    try {
                        if (nodeAutoConfirmService.confirm(candidate)) {
                            success++;
                        } else {
                            skip++;
                        }
                    } catch (Exception e) {
                        fail++;
                        jobLogService.recordFailure(JobTaskConst.NODE_AUTO_CONFIRM, bizDate,
                                candidate.getDataId(), brief(e), costOf(itemStart));
                        log.warn("环节自动确认失败 dataId={} nodeId={}", candidate.getDataId(), candidate.getId(), e);
                    }
                }
                if (batch.size() < BATCH_SIZE) {
                    break;
                }
            }
            overdue = nodeAutoConfirmService.markOverdue(shardIndex, shardTotal);
            // 先确认、再标记超期、最后推进：过了截止日的环节只会停在「已超期」，不会再被推成「进行中」
            started = nodeService.startPending(shardIndex, shardTotal);
        } catch (Exception e) {
            long cost = System.currentTimeMillis() - jobStart;
            // 异常终止时后续步骤未执行，计数按 0 记；真实失败原因走 handleFail 暴露到调度中心
            jobLogService.recordSummary(JobTaskConst.NODE_AUTO_CONFIRM, bizDate,
                    new JobRunSummary(success, skip, fail, 0, 0, cost));
            log.error("环节自动确认任务异常终止，已处理 成功{} 跳过{} 失败{}", success, skip, fail, e);
            XxlJobHelper.handleFail(truncate("任务异常终止：" + brief(e)));
            return;
        } finally {
            LockUtil.unlock(lockKey);
        }

        JobRunSummary summary = new JobRunSummary(success, skip, fail, overdue, started,
                System.currentTimeMillis() - jobStart);
        jobLogService.recordSummary(JobTaskConst.NODE_AUTO_CONFIRM, bizDate, summary);
        String message = summary.describe();
        XxlJobHelper.log(message);
        log.info("环节自动确认完成 {}", message);
        if (summary.hasFailure()) {
            // 存在单条异常时整体标记失败：调度中心的失败告警是这类脏数据唯一的曝光口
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
        String text = e.getClass().getSimpleName() + (message == null ? "" : ": " + message);
        return truncate(text);
    }

    /**
     * 按 XXL-Job 结果信息长度截断
     *
     * @param text 原始文本
     * @return 截断后的文本
     */
    private String truncate(String text) {
        return text.length() <= MESSAGE_MAX_LENGTH ? text : text.substring(0, MESSAGE_MAX_LENGTH);
    }
}
