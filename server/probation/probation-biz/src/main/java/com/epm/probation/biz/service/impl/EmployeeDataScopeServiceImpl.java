package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.security.utils.AuthUtil;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.biz.service.IEmployeeDataScopeService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IOrgService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 管理端数据范围服务实现
 *
 * <p>一期映射口径：登录人 {@code empId} → 员工主档 {@code dept_id} → {@code ep_org}
 * 子树。超管返回 null 表示全量。映射不到时返回空列表，宁可查不到也不放行全部。
 *
 * <p>DHR 角色授权的 {@code sys_dept} 到基座 {@code ep_org} 的映射尚未定义（QD-31），
 * 本期不使用 {@code AuthUser.dataDeptIds}——它是 Long 型雪花 ID，与基座字符串 ID
 * 无法对应，强行用会静默查不到数据且不报错【设计 8.2】。
 */
@Slf4j
@AllArgsConstructor
@Service
public class EmployeeDataScopeServiceImpl implements IEmployeeDataScopeService {

    private final IEmployeeService employeeService;
    private final IOrgService orgService;

    @Override
    public List<String> visibleDeptIds() {
        if (AuthUtil.isSuper()) {
            return null;
        }
        String empId = AuthUtil.getUser() == null ? null : AuthUtil.getUser().getEmpId();
        if (StrUtil.isBlank(empId)) {
            log.warn("登录用户未绑定基座 empId，数据范围置空");
            return List.of();
        }
        Employee employee = employeeService.findProbation(empId);
        if (employee == null) {
            // 登录人不在试用期主档（HR 也可能是这种情况）：无法定位其部门，范围置空
            log.warn("登录人 empId 未在试用期主档定位到，数据范围置空 empId={}", empId);
            return List.of();
        }
        return orgService.selfAndChildIds(employee.getDeptId());
    }

    @Override
    public boolean canAccess(String dataId) {
        if (AuthUtil.isSuper()) {
            return true;
        }
        Employee target = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId));
        if (target == null) {
            return false;
        }
        List<String> visible = visibleDeptIds();
        return CollUtil.isNotEmpty(visible) && visible.contains(target.getDeptId());
    }
}
