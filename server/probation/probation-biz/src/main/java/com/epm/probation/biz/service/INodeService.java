package com.epm.probation.biz.service;

import com.epm.common.jdbc.base.IService;
import com.epm.probation.api.dto.adjust.PostponePlan;
import com.epm.probation.api.entity.EmpNode;

import java.util.List;

/**
 * 员工环节服务
 *
 * <p>确认动作是一个整体：校验 → 改状态 → 写流程记录 → 记账 → 推进后续环节 → 回流事项与评估状态，
 * 必须在同一事务内完成。任何一步单独对外暴露，都会让「环节已完成但事项没完成」这种
 * 中间态被其他入口读到。
 */
public interface INodeService extends IService<EmpNode> {

    /**
     * 执行人确认环节
     *
     * @param nodeId 环节主键
     * @param dataId 数据ID，用于校验环节归属，防止用别人的 nodeId 越权
     * @param remark 备注，可空
     */
    void confirm(Long nodeId, String dataId, String remark);

    /**
     * 每日推进：把已到开始时间且前置满足的待开始环节置为进行中
     *
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @return 本次推进的环节数
     */
    int startPending(int shardIndex, int shardTotal);

    /**
     * 管理端改派环节执行人
     *
     * <p>条件带 dataId 与非终态，避免用别人的 nodeId 改派，也防止校验通过后状态变化。
     * 改派后执行人类型置「指定人员」，不再沿用原来的自动匹配来源。
     *
     * @param nodeId       环节主键
     * @param dataId       数据ID
     * @param executorId   新执行人员工ID
     * @param executorName 新执行人姓名
     * @return 是否更新成功
     */
    boolean reassignExecutor(Long nodeId, String dataId, String executorId, String executorName);

    /**
     * 延期转正：按新转正日更新环节起止，必要时把结果确认退回待开始
     *
     * <p>只有「结果确认已完成」才退回并写 {@code FLOW_RETURN} 流程记录，其余状态保留，
     * 由 00:00 任务按新日期推进。
     *
     * @param dataId       数据ID
     * @param nodes        新起止计划
     * @param operatorId   操作人ID，可空
     * @param operatorName 操作人名称，可空
     * @param allowReset       是否允许退回结果确认；配置关闭时只更新起止
     * @return 结果确认是否发生了退回
     */
    boolean applyPostpone(String dataId, List<PostponePlan.PostponeNodeDate> nodes,
                          String operatorId, String operatorName, boolean allowReset);
}
