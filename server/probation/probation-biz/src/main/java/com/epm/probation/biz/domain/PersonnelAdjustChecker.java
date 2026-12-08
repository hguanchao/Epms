package com.epm.probation.biz.domain;

import com.epm.common.core.constant.IntConst;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.probation.api.entity.EmpNode;
import com.epm.probation.api.entity.Staff;
import com.epm.probation.api.enums.NodeStatusEnum;

import java.util.List;

/**
 * 人员调整判定（纯函数）
 *
 * <p>可改的执行人范围是「非终态环节」，候选范围是「在职 + 数据权限内」的基座员工副本。
 * 一期口径登记见设计文档 M-07：不猜角色与候选人的业务关系，只按可见部门收口。
 */
public final class PersonnelAdjustChecker {

    private PersonnelAdjustChecker() {
    }

    /**
     * 环节执行人是否可调整
     *
     * @param node 环节，可为 null
     * @return 判定结果
     */
    public static AdminCheck nodeEditable(EmpNode node) {
        if (node == null) {
            return AdminCheck.reject("环节不存在");
        }
        if (NodeStatusEnum.isFinal(node.getStatus())) {
            return AdminCheck.reject("环节已结束，不可调整执行人");
        }
        return AdminCheck.allow();
    }

    /**
     * 候选人是否在可见范围内
     *
     * @param staff          基座员工副本，可为 null
     * @param visibleDeptIds 可见部门；null 表示超管全量
     * @return true 表示可作为候选
     */
    public static boolean candidateVisible(Staff staff, List<String> visibleDeptIds) {
        if (staff == null || !ObjUtil.equals(IntConst.ONE, staff.getStatus())) {
            return false;
        }
        if (visibleDeptIds == null) {
            return true;
        }
        return CollUtil.isNotEmpty(visibleDeptIds) && visibleDeptIds.contains(staff.getDeptId());
    }
}
