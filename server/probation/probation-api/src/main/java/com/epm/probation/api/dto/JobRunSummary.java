package com.epm.probation.api.dto;

/**
 * 跑批执行结果汇总
 *
 * <p>批次级汇总写一条 {@code ep_job_log}（{@code data_id} 为空串），
 * 单条失败另写明细行。汇总行与明细行分开，是为了让「今天这个任务跑没跑、
 * 处理了多少、失败多少」一次查询就能回答，不用聚合上万条明细。
 *
 * @param success 自动确认成功条数
 * @param skip    状态已变更而跳过的条数（幂等重跑的正常结果，不是错误）
 * @param fail    异常条数
 * @param overdue 标记为已超期的条数
 * @param started 从待开始推进为进行中的条数
 * @param costMs  总耗时 ms
 */
public record JobRunSummary(int success, int skip, int fail, int overdue, int started, long costMs) {

    /**
     * 是否存在失败
     *
     * @return true 表示至少一条异常，汇总行状态应记为失败
     */
    public boolean hasFailure() {
        return fail > 0;
    }

    /**
     * 生成可直接写进 {@code fail_reason} 的摘要
     *
     * <p>成功也写摘要（而不是留空），否则运维只能看到一行 status=1，
     * 无法区分「跑了 0 条」和「跑了 8000 条全部跳过」。
     *
     * @return 摘要文本
     */
    public String describe() {
        return String.format("自动确认 %d 条，跳过 %d 条，失败 %d 条，标记超期 %d 条，推进进行中 %d 条，耗时 %d ms",
                success, skip, fail, overdue, started, costMs);
    }
}
