package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.probation.api.dto.adjust.PostponePlan;
import com.epm.probation.api.entity.EmpNode;
import com.epm.probation.api.entity.NodeRecord;
import com.epm.probation.api.enums.CompleteModeEnum;
import com.epm.probation.api.enums.ExecutorTypeEnum;
import com.epm.probation.api.enums.NodeActionEnum;
import com.epm.probation.api.enums.NodeStatusEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.biz.domain.NodeConfirmCheck;
import com.epm.probation.biz.domain.NodeConfirmChecker;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.mapper.NodeRecordMapper;
import com.epm.probation.api.enums.CalcSourceEnum;
import com.epm.probation.biz.service.IAssessmentService;
import com.epm.probation.biz.service.IEmpItemService;
import com.epm.probation.biz.service.IEmployeeIdentityService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.INodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 员工环节服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NodeServiceImpl extends ServiceImpl<EmpNodeMapper, EmpNode> implements INodeService {

    /**
     * 流程记录备注列宽
     */
    private static final int REMARK_MAX_LENGTH = 500;

    private final IEmployeeIdentityService identityService;

    private final IEmpItemService empItemService;

    private final IEmployeeService employeeService;

    private final IAssessmentService assessmentService;

    private final NodeRecordMapper nodeRecordMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(Long nodeId, String dataId, String remark) {
        EmpNode node = getById(nodeId);
        if (node == null || !ObjUtil.equals(node.getDataId(), dataId)) {
            // 不区分「不存在」与「不属于该员工」：区分开就能用它探测别人有没有这个环节
            throw new ServiceException("环节不存在");
        }
        String operatorEmpId = identityService.currentEmpId();
        NodeConfirmCheck check = NodeConfirmChecker.check(node, operatorEmpId, LocalDate.now());
        if (check.idempotent()) {
            // 已确认过：返回成功但不写记录，防止连点产生两条时间轴
            return;
        }
        if (!check.allowed()) {
            throw new ServiceException(check.message());
        }

        boolean updated = update(Wrappers.<EmpNode>lambdaUpdate()
                .eq(EmpNode::getId, nodeId)
                .in(EmpNode::getStatus,
                        NodeStatusEnum.IN_PROGRESS.getCode(), NodeStatusEnum.OVERDUE.getCode())
                .set(EmpNode::getStatus, NodeStatusEnum.COMPLETED.getCode())
                .set(EmpNode::getCompleteMode, CompleteModeEnum.MANUAL.getCode())
                .set(EmpNode::getCompleteTime, DateUtil.now()));
        if (!updated) {
            // 条件带状态：影响 0 行说明并发请求已经改过这一行
            EmpNode latest = getById(nodeId);
            if (latest != null && NodeStatusEnum.COMPLETED.getCode().equals(latest.getStatus())) {
                return;
            }
            throw new ServiceException("环节状态已变化，请刷新后重试");
        }

        writeRecord(node, operatorEmpId, remark);
        empItemService.touchInProgress(node.getItemId());
        if (NodeTypeEnum.TARGET_CONFIRM.getCode().equals(node.getNodeType())) {
            // 终评记账：结果确认的启动前置【设计 4.3.2】
            empItemService.markAccounted(node.getItemId());
        }
        // 同事务推进后续环节，目标确认刚完成时结果确认立即可见，不必等次日任务
        baseMapper.startPendingByDataId(dataId, LocalDate.now());
        if (NodeTypeEnum.RESULT_CONFIRM.getCode().equals(node.getNodeType())) {
            // 结果确认产出分数，员工端刷新即能看到；03:00 任务只补漏算的档案
            assessmentService.calculate(dataId, CalcSourceEnum.NODE_COMPLETE.getCode());
        }
        completeItemIfReady(node.getItemId(), dataId);
    }

    @Override
    public int startPending(int shardIndex, int shardTotal) {
        int started = baseMapper.startPendingBatch(LocalDate.now(), shardIndex, shardTotal);
        if (started > 0) {
            // 事项状态跟着环节走：有环节开始，事项就不该还停在「未开始」
            empItemService.touchInProgressBatch(shardIndex, shardTotal);
        }
        return started;
    }

    /**
     * 环节全部终态时完成事项；全部事项完成时把评估状态置「已完成」
     *
     * @param itemId 事项主键
     * @param dataId 数据ID
     */
    private void completeItemIfReady(Long itemId, String dataId) {
        if (!empItemService.tryComplete(itemId)) {
            return;
        }
        if (!empItemService.hasUnfinished(dataId)) {
            employeeService.markAssessCompleted(dataId);
        }
    }

    /**
     * 写流程记录
     *
     * <p>只记人工动作：自动确认不进时间轴【设计 4.3.4】。
     *
     * @param node          环节
     * @param operatorEmpId 操作人员工ID
     * @param remark        备注
     */
    private void writeRecord(EmpNode node, String operatorEmpId, String remark) {
        NodeRecord record = new NodeRecord();
        record.setDataId(node.getDataId());
        record.setNodeType(node.getNodeType());
        record.setActionType(NodeActionEnum.MANUAL_CONFIRM.getCode());
        record.setOperatorId(operatorEmpId);
        record.setOperatorName(identityService.currentEmpName());
        record.setOperateTime(DateUtil.now());
        record.setRemark(StrUtil.isBlank(remark) ? null : truncate(remark));
        nodeRecordMapper.insert(record);
    }

    /**
     * 备注按列宽截断
     *
     * @param remark 原始备注
     * @return 不超过 500 字符的备注
     */
    private String truncate(String remark) {
        return remark.length() <= REMARK_MAX_LENGTH ? remark : remark.substring(0, REMARK_MAX_LENGTH);
    }

    @Override
    public boolean reassignExecutor(Long nodeId, String dataId, String executorId, String executorName) {
        return update(Wrappers.<EmpNode>lambdaUpdate()
                .eq(EmpNode::getId, nodeId)
                .eq(EmpNode::getDataId, dataId)
                .notIn(EmpNode::getStatus, NodeStatusEnum.COMPLETED.getCode(),
                        NodeStatusEnum.TERMINATED.getCode())
                .set(EmpNode::getExecutorId, executorId)
                .set(EmpNode::getExecutorName, executorName)
                .set(EmpNode::getExecutorType, ExecutorTypeEnum.SPECIFIED.getCode()));
    }

    @Override
    public boolean applyPostpone(String dataId, List<PostponePlan.PostponeNodeDate> nodes,
                                 String operatorId, String operatorName, boolean allowReset) {
        boolean resultConfirmReset = false;
        if (nodes == null || nodes.isEmpty()) {
            return false;
        }
        for (PostponePlan.PostponeNodeDate item : nodes) {
            EmpNode current = getById(item.getNodeId());
            if (current == null || !ObjUtil.equals(current.getDataId(), dataId)) {
                throw new ServiceException("环节不存在");
            }
            boolean reset = allowReset
                    && ObjUtil.equals(current.getNodeType(), NodeTypeEnum.RESULT_CONFIRM.getCode())
                    && ObjUtil.equals(current.getStatus(), NodeStatusEnum.COMPLETED.getCode());
            boolean updated = update(Wrappers.<EmpNode>lambdaUpdate()
                    .eq(EmpNode::getId, item.getNodeId())
                    .eq(EmpNode::getDataId, dataId)
                    .set(EmpNode::getStartDate, item.getStartDate())
                    .set(EmpNode::getEndDate, item.getEndDate())
                    .set(reset, EmpNode::getStatus, NodeStatusEnum.PENDING.getCode())
                    .set(reset, EmpNode::getCompleteTime, null)
                    .set(reset, EmpNode::getCompleteMode, null));
            if (!updated) {
                throw new ServiceException("环节状态已变化，请刷新后重试");
            }
            if (reset) {
                writeFlowReturn(current, operatorId, operatorName);
                resultConfirmReset = true;
            }
        }
        return resultConfirmReset;
    }

    /**
     * 延期触发的结果确认退回，是「流程退回」动作的唯一产生处【D-09】
     */
    private void writeFlowReturn(EmpNode node, String operatorId, String operatorName) {
        NodeRecord record = new NodeRecord();
        record.setId(IdWorker.getId());
        record.setDataId(node.getDataId());
        record.setNodeType(node.getNodeType());
        record.setActionType(NodeActionEnum.FLOW_RETURN.getCode());
        record.setOperatorId(operatorId);
        record.setOperatorName(operatorName);
        record.setOperateTime(DateUtil.now());
        record.setRemark("延期转正，结果确认退回待开始");
        nodeRecordMapper.insert(record);
    }
}
