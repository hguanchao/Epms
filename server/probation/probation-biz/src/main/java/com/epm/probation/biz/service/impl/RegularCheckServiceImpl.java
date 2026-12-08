package com.epm.probation.biz.service.impl;

import com.epm.common.core.utils.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.RegularCheckResult;
import com.epm.probation.api.dto.open.RegularCheckDTO;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AssessmentStatusEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.api.vo.SchemeVO;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IRegularCheckService;
import com.epm.probation.biz.service.ISchemeService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 转正校验服务实现【设计 5.3.3、需求 V1.0.3】
 *
 * <p>语义：判断该员工「是否不归本系统管理」。三项全部满足才放行：
 * 试用期状态非试用中、评估状态为方案匹配异常、方案流程传值为空。
 * 只要有一项显示本系统应当管，就阻断要求回试用期管理发起。
 */
@AllArgsConstructor
@Service
public class RegularCheckServiceImpl implements IRegularCheckService {

    private static final String BLOCK_MESSAGE = "请在试用期管理发起转正";

    private final IEmployeeService employeeService;
    private final ISchemeService schemeService;

    @Override
    public RegularCheckResult check(RegularCheckDTO dto) {
        // 1. 数据ID存在且归属该员工才放行（不看状态，数据存在说明归本系统管）。
        // 必须校验归属：基座三入口传 empId + dataId 双入参，若只判断 dataId 存在，
        // 传他人的 dataId 就能绕过「请在试用期管理发起转正」的阻断。
        if (StrUtil.isNotBlank(dto.getProbationDataId())) {
            Employee byId = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                    .eq(Employee::getDataId, dto.getProbationDataId()));
            if (byId != null && ObjUtil.equals(byId.getEmpId(), dto.getEmpId())) {
                return RegularCheckResult.allowed();
            }
        }
        // 2. 三项全满足才放行
        // 不能用 findProbation：它只查「试用中」，这里恰恰要判断「非试用中」
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getEmpId, dto.getEmpId())
                .orderByAsc(Employee::getCreateTime)
                .last("LIMIT 1"));
        boolean notProbation = employee == null
                || !ObjUtil.equals(employee.getProbationStatus(), ProbationStatusEnum.PROBATION.getCode());
        boolean matchError = employee != null && ObjUtil.equals(employee.getAssessmentStatus(),
                AssessmentStatusEnum.MATCH_ERROR.getCode());
        boolean noValueMap = employee == null || employee.getSchemeId() == null
                || schemeValueMapEmpty(employee.getSchemeId());
        if (notProbation && matchError && noValueMap) {
            return RegularCheckResult.allowed();
        }
        return RegularCheckResult.reject(BLOCK_MESSAGE);
    }

    /**
     * 方案是否没有流程传值
     *
     * @param schemeId 方案版本行id
     * @return true 表示没有传值映射
     */
    private boolean schemeValueMapEmpty(Long schemeId) {
        SchemeVO scheme = schemeService.detail(schemeId);
        return scheme == null || CollUtil.isEmpty(scheme.getValueMaps());
    }
}
