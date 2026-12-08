package com.epm.probation.api.dto;

import lombok.Data;

/**
 * 08:00 催办任务执行汇总
 */
@Data
public class UrgeJobSummary {

    /**
     * 本次实际发送的接收人数
     */
    private int sent;

    /**
     * 同天已催过被幂等跳过的接收人数
     */
    private int skipped;

    /**
     * 发送失败人数
     */
    private int failed;

    /**
     * 覆盖的待办环节数
     */
    private int nodeCount;

    public UrgeJobSummary(int sent, int skipped, int failed, int nodeCount) {
        this.sent = sent;
        this.skipped = skipped;
        this.failed = failed;
        this.nodeCount = nodeCount;
    }
}
