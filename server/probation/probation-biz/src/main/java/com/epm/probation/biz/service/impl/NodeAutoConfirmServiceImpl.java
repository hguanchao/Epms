package com.epm.probation.biz.service.impl;

import com.epm.probation.api.dto.NodeDueCandidate;
import com.epm.probation.api.enums.CalcSourceEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.biz.mapper.EmpItemMapper;
import com.epm.probation.biz.mapper.EmpNodeMapper;
import com.epm.probation.biz.service.IAssessmentService;
import com.epm.probation.biz.service.INodeAutoConfirmService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 环节自动确认服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NodeAutoConfirmServiceImpl implements INodeAutoConfirmService {

    private final EmpNodeMapper empNodeMapper;

    private final EmpItemMapper empItemMapper;

    private final IAssessmentService assessmentService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean confirm(NodeDueCandidate candidate) {
        // 状态条件在 SQL 里，影响行数为 0 即「已被别人处理」，不是异常
        int updated = empNodeMapper.completeNode(candidate.getId());
        if (updated == 0) {
            return false;
        }
        // 目标确认完成即视为终评记账完成，作为结果确认环节的启动前置【设计 4.3.2】
        if (NodeTypeEnum.TARGET_CONFIRM.getCode().equals(candidate.getNodeType())
                && candidate.getItemId() != null) {
            empItemMapper.markAccounted(candidate.getItemId());
        }
        if (NodeTypeEnum.RESULT_CONFIRM.getCode().equals(candidate.getNodeType())) {
            // 自动确认与人工确认走同一个汇算入口，否则只有人工确认的员工有分数
            assessmentService.calculate(candidate.getDataId(), CalcSourceEnum.NODE_COMPLETE.getCode());
        }
        return true;
    }

    @Override
    public int markOverdue(int shardIndex, int shardTotal) {
        // 单条 update，无需事务包装；分片条件与自动确认保持一致，避免多实例重复写
        return empNodeMapper.markOverdue(shardIndex, shardTotal);
    }
}
