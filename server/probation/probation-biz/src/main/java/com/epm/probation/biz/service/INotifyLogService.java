package com.epm.probation.biz.service;

import com.epm.probation.api.entity.NotifyLog;

import java.util.Date;
import java.util.List;

/**
 * 通知记录服务（本地消息表）
 */
public interface INotifyLogService {

    /**
     * 写入发送记录
     *
     * <p>催办不受「同天不重复」限制，调用方需在 dataId 上带唯一后缀避开表唯一键。
     */
    void record(NotifyLog log);

    /**
     * 按主键查记录
     */
    NotifyLog getById(Long id);

    /**
     * 更新投递状态
     *
     * @param id            主键
     * @param status        目标状态（NotifyStatusConst）
     * @param failReason    失败原因，成功传 null
     * @param retryCount    已重试次数
     * @param nextRetryTime 下次重试时间，无需重试传 null
     * @return 是否更新成功
     */
    boolean updateDelivery(Long id, int status, String failReason, int retryCount, Date nextRetryTime);

    /**
     * 查出待重投的记录：status ∈ {0, 2} 且到达重试时间且未超上限
     *
     * @param now      当前时间
     * @param maxRetry 最大重试次数
     * @param limit    单批条数
     * @return 待重投记录，按创建时间升序
     */
    List<NotifyLog> listRetryable(Date now, int maxRetry, int limit);
}
