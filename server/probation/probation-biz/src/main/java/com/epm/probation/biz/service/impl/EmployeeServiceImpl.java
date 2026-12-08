package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.utils.DateUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.probation.api.dto.adjust.PostponePlan;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.AiSummaryStatusEnum;
import com.epm.probation.api.enums.AssessmentStatusEnum;
import com.epm.probation.api.enums.FlowStatusEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.api.enums.VerifyStatusEnum;
import com.epm.probation.biz.mapper.EmployeeMapper;
import com.epm.probation.biz.service.IEmployeeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 试用期员工主档服务实现
 */
@Slf4j
@Service
public class EmployeeServiceImpl extends ServiceImpl<EmployeeMapper, Employee> implements IEmployeeService {

    /**
     * 匹配状态：异常（该字段暂无枚举，1成功 2异常，0待匹配）
     */
    private static final int MATCH_ERROR = 2;

    @Override
    public Employee findProbation(String empId) {
        List<Employee> list = list(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getEmpId, empId)
                .eq(Employee::getProbationStatus, ProbationStatusEnum.PROBATION.getCode())
                .orderByAsc(Employee::getCreateTime));
        if (list.isEmpty()) {
            return null;
        }
        if (list.size() > IntConst.ONE) {
            log.warn("员工存在 {} 条试用中记录，按创建时间最早一条处理，empId={}", list.size(), empId);
        }
        return list.get(0);
    }

    @Override
    public boolean updateWithVersion(Employee current, Employee patch) {
        patch.setVersion(current.getVersion() + IntConst.ONE);
        return update(patch, Wrappers.<Employee>lambdaUpdate()
                .eq(Employee::getId, current.getId())
                .eq(Employee::getVersion, current.getVersion()));
    }

    @Override
    public void markMatchError(String dataId) {
        update(Wrappers.<Employee>lambdaUpdate()
                .eq(Employee::getDataId, dataId)
                .set(Employee::getMatchStatus, MATCH_ERROR)
                .set(Employee::getAssessmentStatus, AssessmentStatusEnum.MATCH_ERROR.getCode())
                .set(Employee::getMatchTime, DateUtil.now()));
    }

    @Override
    public boolean markAssessCompleted(String dataId) {
        return update(Wrappers.<Employee>lambdaUpdate()
                .eq(Employee::getDataId, dataId)
                .eq(Employee::getAssessmentStatus, AssessmentStatusEnum.IN_PROGRESS.getCode())
                .set(Employee::getAssessmentStatus, AssessmentStatusEnum.COMPLETED.getCode()));
    }

    @Override
    public boolean markScored(String dataId, BigDecimal score) {
        return update(Wrappers.<Employee>lambdaUpdate()
                .eq(Employee::getDataId, dataId)
                .set(Employee::getFinalScore, score)
                .set(Employee::getScoreTime, DateUtil.now()));
    }

    @Override
    public boolean markVerified(String dataId, Integer status, String detail) {
        return update(Wrappers.<Employee>lambdaUpdate()
                .eq(Employee::getDataId, dataId)
                .set(Employee::getVerifyStatus, status)
                .set(Employee::getVerifyDetail, detail));
    }

    @Override
    public boolean resetVerify(String dataId) {
        return update(Wrappers.<Employee>lambdaUpdate()
                .eq(Employee::getDataId, dataId)
                .set(Employee::getVerifyStatus, VerifyStatusEnum.PENDING.getCode())
                .set(Employee::getVerifyDetail, null));
    }

    @Override
    public boolean markLaunchSuccess(String dataId, String billId, String billCode) {
        return update(Wrappers.<Employee>lambdaUpdate()
                .eq(Employee::getDataId, dataId)
                .set(Employee::getBillId, billId)
                .set(Employee::getBillCode, billCode)
                .set(Employee::getLaunchTime, DateUtil.now()));
    }

    @Override
    public boolean markLaunchFailed(String dataId) {
        return update(Wrappers.<Employee>lambdaUpdate()
                .eq(Employee::getDataId, dataId)
                .set(Employee::getFlowStatus, FlowStatusEnum.LAUNCH_FAILED.getCode()));
    }

    @Override
    public boolean markAiResult(String dataId, Integer aiResult) {
        return update(Wrappers.<Employee>lambdaUpdate()
                .eq(Employee::getDataId, dataId)
                .set(Employee::getAiResult, aiResult));
    }

    @Override
    public boolean markAiSummary(String dataId, Integer status, Integer failReason) {
        return update(Wrappers.<Employee>lambdaUpdate()
                .eq(Employee::getDataId, dataId)
                .set(Employee::getAiSummaryStatus, status)
                .set(Employee::getAiFailReason, failReason));
    }

    @Override
    public boolean markFlowCallback(String dataId, Integer status, String billId,
                                    String billCode, Date callbackTime) {
        return update(Wrappers.<Employee>lambdaUpdate()
                .eq(Employee::getDataId, dataId)
                .set(Employee::getFlowStatus, status)
                .set(Employee::getBillId, billId)
                .set(Employee::getBillCode, billCode)
                .set(Employee::getCallbackTime, callbackTime == null ? DateUtil.now() : callbackTime));
    }

    @Override
    public boolean updateNavigator(String dataId, String navigatorId, String navigatorName) {
        return update(Wrappers.<Employee>lambdaUpdate()
                .eq(Employee::getDataId, dataId)
                .in(Employee::getFlowStatus, FlowStatusEnum.PENDING_LAUNCH.getCode(),
                        FlowStatusEnum.LAUNCH_FAILED.getCode())
                .set(Employee::getNavigatorId, navigatorId)
                .set(Employee::getNavigatorName, navigatorName));
    }

    @Override
    public boolean applyPostpone(Employee current, PostponePlan plan, Integer aiSummaryStatus,
                                 boolean resetStatuses) {
        Employee patch = new Employee();
        patch.setExpectedRegularDate(plan.getExpectedRegularDate());
        patch.setApplyDate(plan.getApplyDate());
        patch.setVerifyDate(plan.getVerifyDate());
        if (resetStatuses) {
            // 得分与出分时间同事务清空：冻结判定读 final_score，只清一个会留下永久不可更新的脏状态
            patch.setFinalScore(null);
            patch.setScoreTime(null);
            patch.setVerifyStatus(VerifyStatusEnum.PENDING.getCode());
            patch.setVerifyDetail(null);
            patch.setAiResult(AiResultEnum.UN_EVALUATED.getCode());
            patch.setAiSummaryStatus(aiSummaryStatus);
            patch.setAiFailReason(null);
        }
        return updateWithVersion(current, patch);
    }

    @Override
    public boolean clearAssignment(Employee current) {
        Employee patch = new Employee();
        patch.setSchemeId(null);
        patch.setSchemeType(null);
        patch.setMatchType(null);
        patch.setMatchStatus(IntConst.ZERO);
        patch.setMatchTime(null);
        patch.setExpectedRegularDate(null);
        patch.setApplyDate(null);
        patch.setVerifyDate(null);
        patch.setNavigatorId(null);
        patch.setNavigatorName(null);
        patch.setFinalScore(null);
        patch.setScoreTime(null);
        patch.setVerifyStatus(VerifyStatusEnum.PENDING.getCode());
        patch.setVerifyDetail(null);
        patch.setAiResult(AiResultEnum.UN_EVALUATED.getCode());
        patch.setAiSummaryStatus(ObjUtil.equals(current.getAiEvalEnabled(), IntConst.ONE)
                ? AiSummaryStatusEnum.NOT_SUMMARIZED.getCode()
                : AiSummaryStatusEnum.NOT_REQUIRED.getCode());
        patch.setAiFailReason(null);
        // 评估状态由后续 freeze 或 markMatchError 覆盖，中间态不对外暴露
        patch.setAssessmentStatus(null);
        return updateWithVersion(current, patch);
    }
}
