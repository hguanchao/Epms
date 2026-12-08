package com.epm.probation.biz.domain;

import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.entity.EmpNode;
import com.epm.probation.api.enums.NodeStatusEnum;

import java.time.LocalDate;
import java.util.Set;

/**
 * 环节确认校验器（服务端二次校验）
 *
 * <p>口径固定为设计 4.3.3 的五步，顺序不能换：
 * 执行人 → 归属与状态 → 开始时间 → 幂等。执行人放第一位是为了让越权请求
 * 在读到任何状态前就被拒绝；幂等放在状态判断之前，否则「已完成」会被当成非法状态报错。
 *
 * <p>纯函数，不查库：环节由调用方查好传入，便于用单测把每条分支固定下来。
 */
public final class NodeConfirmChecker {

    /**
     * 可确认的状态：进行中、已超期
     */
    private static final Set<NodeStatusEnum> CONFIRMABLE =
            Set.of(NodeStatusEnum.IN_PROGRESS, NodeStatusEnum.OVERDUE);

    private NodeConfirmChecker() {
    }

    /**
     * 校验当前登录人能否确认该环节
     *
     * @param node          环节，可为 null（不存在）
     * @param operatorEmpId 当前登录人的基座员工ID
     * @param today         业务日期
     * @return 校验结果
     */
    public static NodeConfirmCheck check(EmpNode node, String operatorEmpId, LocalDate today) {
        if (node == null) {
            return NodeConfirmCheck.reject("环节不存在");
        }
        if (StrUtil.isBlank(operatorEmpId)) {
            return NodeConfirmCheck.reject("未获取到当前登录人的员工身份");
        }
        if (!ObjUtil.equals(node.getExecutorId(), operatorEmpId)) {
            return NodeConfirmCheck.reject("当前用户不是该环节执行人");
        }
        if (NodeStatusEnum.COMPLETED.getCode().equals(node.getStatus())) {
            // 重复点击：返回成功但不写记录，前端不需要区分「刚确认」与「早就确认过」
            return NodeConfirmCheck.alreadyConfirmed();
        }
        if (NodeStatusEnum.TERMINATED.getCode().equals(node.getStatus())) {
            return NodeConfirmCheck.reject("环节已终止，无法确认");
        }
        NodeStatusEnum status = NodeStatusEnum.of(node.getStatus());
        if (status == null || !CONFIRMABLE.contains(status)) {
            return NodeConfirmCheck.reject("环节尚未开始，不能确认");
        }
        if (node.getStartDate() != null && today.isBefore(node.getStartDate())) {
            // 状态理应在到达开始时间后才推进，这里再挡一次：生成时算错日期不至于被人提前确认
            return NodeConfirmCheck.reject("环节未到开始时间");
        }
        return NodeConfirmCheck.allow();
    }
}
