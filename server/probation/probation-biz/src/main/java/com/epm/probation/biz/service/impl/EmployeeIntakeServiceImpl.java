package com.epm.probation.biz.service.impl;

import com.epm.common.core.constant.IntConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.dto.IntakeResult;
import com.epm.probation.api.dto.open.EmployeePushDTO;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.entity.Org;
import com.epm.probation.api.entity.Staff;
import com.epm.probation.api.enums.ChangeEventEnum;
import com.epm.probation.api.enums.FlowStatusEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.biz.domain.IntakeDecider;
import com.epm.probation.biz.domain.TerminalStateHandler;
import com.epm.probation.biz.service.IEmployeeIntakeService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IOrgService;
import com.epm.probation.biz.service.IStaffService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 任职推送建档服务实现
 *
 * <p>处理顺序严格按需求 3.3，不能调换：先查在册（有就更新，没有才判条件），
 * 状态判断内部先判已通过再判离职。两处顺序错了都会出错——先判条件会漏掉
 * 「已转正员工改部门」的更新，先判离职会把「转正后离职」判成未通过。
 */
@Slf4j
@Service
@AllArgsConstructor
public class EmployeeIntakeServiceImpl implements IEmployeeIntakeService {

    /**
     * 匹配状态：待匹配（{@code ep_employee.match_status}）
     */
    private static final int MATCH_PENDING = 0;

    /**
     * 校验状态：待验证（{@code ep_employee.verify_status}）
     */
    private static final int VERIFY_PENDING = 1;

    /**
     * AI 总结状态：未总结（{@code ep_employee.ai_summary_status}）
     */
    private static final int AI_SUMMARY_NONE = 1;

    /**
     * AI 评估结果：未评估（{@code ep_employee.ai_result}）
     */
    private static final int AI_RESULT_NONE = 4;

    private final IEmployeeService employeeService;

    private final IOrgService orgService;

    private final IStaffService staffService;

    private final TerminalStateHandler terminalStateHandler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IntakeResult handle(EmployeePushDTO dto) {
        Employee current = employeeService.findProbation(dto.getEmpId());
        Org org = orgService.findByDeptId(dto.getDeptId());
        if (org == null) {
            // 主数据缺失不阻断建档（4.1.3），deptPath 用兜底值，次日同步后由下一次推送修正
            log.warn("组织副本缺失，deptId={}，deptPath 使用兜底值，empId={}", dto.getDeptId(), dto.getEmpId());
        }
        String deptCategory = resolveDeptCategory(dto, org);
        Hrbp hrbp = resolveHrbp(org, dto.getEmpId());

        if (current != null) {
            return updateExisting(current, dto, org, deptCategory, hrbp);
        }
        if (!IntakeDecider.shouldIntake(deptCategory, dto.getEmploymentType(), dto.getPostStatus())) {
            return IntakeResult.ignored("未满足试用期条件A/B，不建档");
        }
        if (ChangeEventEnum.isLeave(dto.getChangeEvent())) {
            // 无在册记录时离职不建档：否则会给已离职的人凭空建一条试用期档案
            return IntakeResult.ignored("离职且无试用中记录，不建档");
        }
        return createNew(dto, org, deptCategory, hrbp);
    }

    /**
     * 更新在册记录
     *
     * @param current      当前记录
     * @param dto          推送报文
     * @param org          组织
     * @param deptCategory 部门类别
     * @param hrbp         HRBP 解析结果，可为 null
     * @return 处理结果
     */
    private IntakeResult updateExisting(Employee current, EmployeePushDTO dto, Org org,
                                        String deptCategory, Hrbp hrbp) {
        ProbationStatusEnum status = IntakeDecider.decideStatus(dto.getPostStatus(), dto.getChangeEvent());
        Employee patch = new Employee();
        fillProfile(patch, dto, org, deptCategory, hrbp);
        if (status != ProbationStatusEnum.PROBATION) {
            // 终止信息取本次任职记录的开始日期（需求 3.3）
            patch.setEndAssignId(dto.getAssignRecordId());
            patch.setEndDate(dto.getStartDate());
        }
        patch.setProbationStatus(status.getCode());
        if (!employeeService.updateWithVersion(current, patch)) {
            // 条件里带旧版本号，影响 0 行说明这一行已被另一条推送改过：让基座重推，不做静默覆盖
            throw new ServiceException("档案已被并发更新，请重推任职记录：" + dto.getAssignRecordId());
        }
        // 与基座回传共用终态处理器：先到的入口终止环节，后到的因评估已完成而幂等跳过【设计 4.8】
        terminalStateHandler.onTerminal(employeeService.getById(current.getId()));
        IntakeResult result = new IntakeResult();
        result.setDataId(current.getDataId());
        result.setCreated(false);
        result.setProbationStatus(status);
        return result;
    }

    /**
     * 新建试用期档案
     *
     * @param dto          推送报文
     * @param org          组织
     * @param deptCategory 部门类别
     * @param hrbp         HRBP 解析结果，可为 null
     * @return 处理结果
     */
    private IntakeResult createNew(EmployeePushDTO dto, Org org, String deptCategory, Hrbp hrbp) {
        Employee entity = new Employee();
        entity.setDataId(dto.getAssignRecordId() + "_" + dto.getEmpId());
        entity.setEmpId(dto.getEmpId());
        entity.setStartAssignId(dto.getAssignRecordId());
        entity.setStartDate(dto.getStartDate());
        fillProfile(entity, dto, org, deptCategory, hrbp);
        entity.setProbationStatus(ProbationStatusEnum.PROBATION.getCode());
        entity.setMatchStatus(MATCH_PENDING);
        entity.setVerifyStatus(VERIFY_PENDING);
        entity.setFlowStatus(FlowStatusEnum.PENDING_LAUNCH.getCode());
        entity.setAiSummaryStatus(AI_SUMMARY_NONE);
        entity.setAiResult(AI_RESULT_NONE);
        entity.setAssessRequired(IntConst.ZERO);
        entity.setAiEvalEnabled(IntConst.ZERO);
        entity.setVersion(IntConst.ZERO);
        employeeService.save(entity);

        IntakeResult result = new IntakeResult();
        result.setDataId(entity.getDataId());
        result.setCreated(true);
        result.setProbationStatus(ProbationStatusEnum.PROBATION);
        return result;
    }

    /**
     * 填充随推送刷新的档案字段
     *
     * <p>固定字段（数据ID、开始任职记录ID、员工ID、试用期开始日期）不在此列。
     * HRBP 解析为空时不清空原值：主数据临时缺失不应该把已有 HRBP 抹掉。
     *
     * @param entity       待写入实体
     * @param dto          推送报文
     * @param org          组织
     * @param deptCategory 部门类别
     * @param hrbp         HRBP 解析结果，可为 null
     */
    private void fillProfile(Employee entity, EmployeePushDTO dto, Org org, String deptCategory, Hrbp hrbp) {
        entity.setEmpName(dto.getEmpName());
        entity.setLinkAssignId(dto.getAssignRecordId());
        entity.setDeptId(dto.getDeptId());
        entity.setDeptName(dto.getDeptName());
        entity.setDeptPath(resolveDeptPath(dto.getDeptId(), org));
        entity.setDeptCategory(deptCategory);
        entity.setPositionId(dto.getPositionId());
        entity.setPositionName(dto.getPositionName());
        entity.setJobLevel(dto.getJobLevel());
        entity.setEmploymentType(dto.getEmploymentType());
        entity.setPostStatus(dto.getPostStatus());
        entity.setChangeEvent(dto.getChangeEvent());
        entity.setTraineeType(dto.getManageTraineeType());
        entity.setAdminStaffType(dto.getAdminStaffType());
        entity.setLeaderId(dto.getDirectLeaderId());
        entity.setLeaderName(dto.getDirectLeaderName());
        entity.setProbationEndDate(dto.getProbationEndDate());
        entity.setEmail(dto.getEmail());
        if (hrbp != null) {
            entity.setHrbpId(hrbp.id());
            entity.setHrbpName(hrbp.name());
        }
    }

    /**
     * 部门类别：报文优先，组织副本兜底
     *
     * @param dto 推送报文
     * @param org 组织
     * @return 部门类别
     */
    private String resolveDeptCategory(EmployeePushDTO dto, Org org) {
        if (StrUtil.isNotBlank(dto.getDeptCategory())) {
            return dto.getDeptCategory();
        }
        return org == null ? null : org.getDeptCategory();
    }

    /**
     * 部门物化路径
     *
     * <p>组织副本缺失时用 {@code /deptId/} 兜底：{@code ep_employee.dept_path} 不允许为空，
     * 且兜底值不会与真实路径互为前缀，数据权限最多查不到人，不会查到别人。
     *
     * @param deptId 部门ID
     * @param org    组织
     * @return 物化路径
     */
    private String resolveDeptPath(String deptId, Org org) {
        if (org != null && StrUtil.isNotBlank(org.getDeptPath())) {
            return org.getDeptPath();
        }
        return "/" + deptId + "/";
    }

    /**
     * 解析 HRBP：先沿组织路径上溯，再用员工副本兜底
     *
     * @param org   组织
     * @param empId 员工ID
     * @return HRBP，未命中返回 null
     */
    private Hrbp resolveHrbp(Org org, String empId) {
        if (org != null) {
            List<Org> pathOrgs = orgService.listByDeptIds(IntakeDecider.pathDeptIds(org.getDeptPath()));
            Org hit = IntakeDecider.pickHrbp(org.getDeptPath(), pathOrgs);
            if (hit != null) {
                return new Hrbp(hit.getHrbpId(), hit.getHrbpName());
            }
        }
        Staff staff = staffService.findByEmpId(empId);
        if (staff != null && StrUtil.isNotBlank(staff.getHrbpId())) {
            return new Hrbp(staff.getHrbpId(), staff.getHrbpName());
        }
        log.warn("HRBP 未解析到，档案留空，empId={}，deptId={}", empId, org == null ? null : org.getDeptId());
        return null;
    }

    /**
     * HRBP 解析结果
     *
     * @param id   HRBP ID
     * @param name HRBP 名称
     */
    private record Hrbp(String id, String name) {
    }
}
