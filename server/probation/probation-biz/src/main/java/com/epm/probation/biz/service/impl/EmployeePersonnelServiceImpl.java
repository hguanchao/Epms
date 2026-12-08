package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.adjust.NodeExecutorDTO;
import com.epm.probation.api.dto.adjust.PersonnelAdjustDTO;
import com.epm.probation.api.entity.EmpNode;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.Staff;
import com.epm.probation.api.enums.NodeStatusEnum;
import com.epm.probation.api.enums.NodeTypeEnum;
import com.epm.probation.api.vo.NavigatorNodeVO;
import com.epm.probation.api.vo.StaffOptionVO;
import com.epm.probation.biz.domain.AdminCheck;
import com.epm.probation.biz.domain.AdminOperationChecker;
import com.epm.probation.biz.domain.PersonnelAdjustChecker;
import com.epm.probation.biz.service.IEmployeeDataScopeService;
import com.epm.probation.biz.service.IEmployeePersonnelService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.INodeService;
import com.epm.probation.biz.service.IStaffService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 管理端人员调整实现
 *
 * <p>候选人编号从员工副本回查姓名，不接受前端传姓名；全部校验通过后才写库，
 * 写库时服务层条件再挡一次状态变化【设计 8.1、8.2】。
 */
@AllArgsConstructor
@Service
public class EmployeePersonnelServiceImpl implements IEmployeePersonnelService {

    private final IEmployeeDataScopeService dataScopeService;
    private final IEmployeeService employeeService;
    private final INodeService nodeService;
    private final IStaffService staffService;

    @Override
    public List<StaffOptionVO> candidates(String dataId, String keyword) {
        Employee employee = accessible(dataId);
        if (employee == null) {
            return null;
        }
        return staffService.listActiveCandidates(dataScopeService.visibleDeptIds(), keyword)
                .stream().map(this::toOption).toList();
    }

    @Override
    public List<NavigatorNodeVO> listNodes(String dataId) {
        if (accessible(dataId) == null) {
            return null;
        }
        return nodeService.list(Wrappers.<EmpNode>lambdaQuery()
                        .eq(EmpNode::getDataId, dataId)
                        .orderByAsc(EmpNode::getStartDate))
                .stream().map(this::toNodeRow).toList();
    }

    private NavigatorNodeVO toNodeRow(EmpNode node) {
        NavigatorNodeVO row = new NavigatorNodeVO();
        row.setNodeId(node.getId());
        row.setNodeType(node.getNodeType());
        NodeTypeEnum type = NodeTypeEnum.of(node.getNodeType());
        row.setNodeTypeName(type == null ? String.valueOf(node.getNodeType()) : type.getDesc());
        row.setStatus(node.getStatus());
        NodeStatusEnum status = NodeStatusEnum.of(node.getStatus());
        row.setStatusName(status == null ? String.valueOf(node.getStatus()) : status.getDesc());
        row.setStartDate(node.getStartDate());
        row.setEndDate(node.getEndDate());
        row.setExecutorId(node.getExecutorId());
        row.setExecutorName(node.getExecutorName());
        row.setEditable(PersonnelAdjustChecker.nodeEditable(node).allowed());
        return row;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adjust(String dataId, PersonnelAdjustDTO body) {
        requireAccessible(dataId);
        if (body == null) {
            throw new ServiceException("没有需要调整的人员");
        }
        boolean navigatorChanged = body.getNavigatorId() != null;
        boolean nodesChanged = CollUtil.isNotEmpty(body.getNodes());
        if (!navigatorChanged && !nodesChanged) {
            throw new ServiceException("没有需要调整的人员");
        }
        List<String> visible = dataScopeService.visibleDeptIds();

        String navigatorId = null;
        String navigatorName = null;
        if (navigatorChanged) {
            if (body.getNavigatorId().isEmpty()) {
                // 清空领航员：允许，但环节执行人不能用空串误清空
                navigatorId = "";
            } else {
                Staff staff = requireCandidate(body.getNavigatorId(), visible, "领航员");
                navigatorId = staff.getEmpId();
                navigatorName = staff.getEmpName();
            }
        }

        // 预校验全部环节，失败时一条都不写
        Set<Long> submitted = new HashSet<>();
        List<ExecutorChange> changes = new ArrayList<>();
        if (nodesChanged) {
            for (NodeExecutorDTO input : body.getNodes()) {
                if (input == null || input.getNodeId() == null) {
                    throw new ServiceException("环节主键不能为空");
                }
                if (!submitted.add(input.getNodeId())) {
                    throw new ServiceException("环节重复提交");
                }
                EmpNode node = nodeService.getById(input.getNodeId());
                if (node == null || !ObjUtil.equals(node.getDataId(), dataId)) {
                    throw new ServiceException("环节不存在");
                }
                AdminCheck check = PersonnelAdjustChecker.nodeEditable(node);
                if (!check.allowed()) {
                    throw new ServiceException(check.reason());
                }
                if (StrUtil.isBlank(input.getExecutorId())) {
                    throw new ServiceException("环节执行人不能为空");
                }
                Staff staff = requireCandidate(input.getExecutorId(), visible, "环节执行人");
                changes.add(new ExecutorChange(input.getNodeId(), staff.getEmpId(), staff.getEmpName()));
            }
        }

        if (navigatorChanged && !employeeService.updateNavigator(dataId, navigatorId, navigatorName)) {
            throw new ServiceException("员工状态已变化，请刷新后重试");
        }
        for (ExecutorChange change : changes) {
            if (!nodeService.reassignExecutor(change.nodeId(), dataId, change.executorId(), change.executorName())) {
                throw new ServiceException("环节状态已变化，请刷新后重试");
            }
        }
    }

    /**
     * 对象级校验 + 通用状态条件；不通过返回 null，避免探测
     */
    private Employee accessible(String dataId) {
        if (StrUtil.isBlank(dataId) || !dataScopeService.canAccess(dataId)) {
            return null;
        }
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId));
        if (employee == null || !AdminOperationChecker.check(employee).allowed()) {
            return null;
        }
        return employee;
    }

    private Employee requireAccessible(String dataId) {
        if (StrUtil.isBlank(dataId) || !dataScopeService.canAccess(dataId)) {
            throw new ServiceException("无数据权限");
        }
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId));
        if (employee == null) {
            throw new ServiceException("员工不存在");
        }
        AdminCheck check = AdminOperationChecker.check(employee);
        if (!check.allowed()) {
            throw new ServiceException(check.reason());
        }
        return employee;
    }

    private Staff requireCandidate(String empId, List<String> visible, String label) {
        Staff staff = staffService.findByEmpId(empId);
        if (!PersonnelAdjustChecker.candidateVisible(staff, visible)) {
            throw new ServiceException(label + "候选人不在数据权限范围内或已离职");
        }
        return staff;
    }

    private StaffOptionVO toOption(Staff staff) {
        StaffOptionVO option = new StaffOptionVO();
        option.setEmpId(staff.getEmpId());
        option.setEmpName(staff.getEmpName());
        option.setDeptId(staff.getDeptId());
        option.setDeptName(staff.getDeptName());
        option.setPositionName(staff.getPositionName());
        return option;
    }

    /**
     * 已校验的环节改派内容
     */
    private record ExecutorChange(Long nodeId, String executorId, String executorName) {
    }
}
