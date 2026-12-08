package com.epm.probation.biz.service;

import com.epm.common.jdbc.base.IService;
import com.epm.probation.api.entity.EmpItem;

/**
 * 员工事项服务
 *
 * <p>事项状态由环节推进驱动：有环节开始置「进行中」，环节全部终态置「已完成」。
 * 这两个判定都涉及环节表，所以不在 Controller 或跑批里各写一遍。
 */
public interface IEmpItemService extends IService<EmpItem> {

    /**
     * 置终评内部记账完成
     *
     * @param itemId 事项主键
     */
    void markAccounted(Long itemId);

    /**
     * 事项置为进行中（仅在「未开始」时生效）
     *
     * @param itemId 事项主键
     */
    void touchInProgress(Long itemId);

    /**
     * 批量把「有环节已开始」的未开始事项置为进行中
     *
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @return 影响行数
     */
    int touchInProgressBatch(int shardIndex, int shardTotal);

    /**
     * 环节全部终态时把事项置为已完成
     *
     * @param itemId 事项主键
     * @return true 表示本次确实完成了事项；false 表示还有未完成环节或已是终态
     */
    boolean tryComplete(Long itemId);

    /**
     * 员工下是否还有未完成事项
     *
     * @param dataId 数据ID
     * @return true 表示至少一个事项处于未开始/进行中
     */
    boolean hasUnfinished(String dataId);
}
