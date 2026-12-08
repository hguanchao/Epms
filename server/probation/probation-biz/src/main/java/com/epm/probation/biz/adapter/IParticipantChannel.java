package com.epm.probation.biz.adapter;

import com.epm.probation.api.dto.channel.ParticipantMetricRecord;

import java.time.LocalDate;
import java.util.List;

/**
 * 参才渠道契约（QD-29）
 *
 * <p>参课培训、参才剔除、业绩基础数据三类外部数据统一按「员工 + 指标 + 业务日」拉取，
 * 由各自的同步任务写入落地表后供 {@link IMetricSourceAdapter} 取数。
 * 真实渠道字段未定稿：一期用 {@link StagingParticipantChannel} 读推送落地表，
 * 真实渠道接入时新增实现替换，任务与取数链路不改。
 */
public interface IParticipantChannel {

    /**
     * 渠道名称，用于日志与任务摘要
     */
    String channelName();

    /**
     * 拉取某一业务日的增量数据
     *
     * @param bizDate 业务日期
     * @return 指标记录；无数据返回空列表
     */
    List<ParticipantMetricRecord> pull(LocalDate bizDate);
}
