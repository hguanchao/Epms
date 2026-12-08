package com.epm.probation.biz.service;

import com.epm.probation.api.dto.NodeDueCandidate;

/**
 * 环节自动确认服务
 *
 * <p>把「一条环节的确认动作」收成独立方法，是为了让每条记录跑在自己的事务里：
 * 任务侧捕获异常后继续下一条，不会因为一个员工的脏数据把整批已处理的结果一起回滚。
 */
public interface INodeAutoConfirmService {

    /**
     * 自动确认单个环节
     *
     * @param candidate 候选环节
     * @return true 表示本次确实推进了状态；false 表示状态已变（已人工确认/已终止），属幂等跳过
     */
    boolean confirm(NodeDueCandidate candidate);

    /**
     * 标记已超期环节
     *
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @return 影响行数
     */
    int markOverdue(int shardIndex, int shardTotal);
}
