package com.epm.probation.biz.service;

import com.epm.probation.api.dto.notify.NotifyMessage;
import com.epm.probation.api.entity.NotifyLog;
import com.epm.probation.biz.adapter.NotifyResult;

/**
 * 通知投递编排：本地消息表 + 投递 + 状态推进
 *
 * <p>业务侧先记账（status=待投递）再投递，投递成功推进到「成功」（本地直发）
 * 或「已投递待消费」（MQ）；失败按退避重试，超限置死信。这样即使进程在
 * 「业务成功、消息未发」的窗口被杀死，补偿任务也能按日志重投，不会丢消息。
 */
public interface INotifyDispatcher {

    /**
     * 记账并投递
     *
     * @param draft   待写入的通知日志（dataId/type/receiver 已就绪）
     * @param message 消息内容（同时作为重投快照存入 payload）
     * @return 投递结果
     */
    NotifyResult dispatch(NotifyLog draft, NotifyMessage message);

    /**
     * 按已有日志重投（补偿任务/人工重投）
     *
     * @param logEntry 通知日志（payload 必须存在）
     * @return 投递结果
     */
    NotifyResult redispatch(NotifyLog logEntry);
}
