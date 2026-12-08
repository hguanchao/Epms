package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.cache.utils.LockUtil;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.security.model.AuthUser;
import com.epm.common.security.utils.AuthUtil;
import com.epm.probation.api.dto.adjust.PostponeDTO;
import com.epm.probation.api.dto.adjust.PostponePlan;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.enums.AiSummaryStatusEnum;
import com.epm.probation.api.vo.PostponeResultVO;
import com.epm.probation.biz.config.PostponeProperties;
import com.epm.probation.biz.service.IEmployeeDataScopeService;
import com.epm.probation.biz.service.IEmployeePostponeService;
import com.epm.probation.biz.service.IEmployeeSchemeService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.INodeService;
import com.epm.probation.biz.service.IStandardStateService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;

/**
 * 管理端延期转正实现
 *
 * <p>锁在事务外层：先抢员工级锁，再用编程式事务把主档、环节与标准状态一次写入。
 * 事务方法放私有方法里靠 Spring AOP 不会生效，这里不用注解事务。
 */
@AllArgsConstructor
@Service
public class EmployeePostponeServiceImpl implements IEmployeePostponeService {

    private final IEmployeeDataScopeService dataScopeService;
    private final IEmployeeService employeeService;
    private final IEmployeeSchemeService schemeService;
    private final INodeService nodeService;
    private final IStandardStateService standardStateService;
    private final PostponeProperties properties;
    private final TransactionTemplate transactionTemplate;

    @Override
    public PostponeResultVO postpone(String dataId, PostponeDTO body) {
        if (StrUtil.isBlank(dataId) || !dataScopeService.canAccess(dataId)) {
            throw new ServiceException("无数据权限");
        }
        if (body == null || body.getNewRegularDate() == null) {
            throw new ServiceException("请选择新的预计转正时间");
        }
        String lockKey = "postpone:" + dataId;
        Duration ttl = Duration.ofSeconds(Math.max(properties.getLockSeconds(), 1));
        if (!LockUtil.tryLock(lockKey, ttl)) {
            throw new ServiceException("该员工正在处理中，请稍后重试");
        }
        try {
            Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                    .eq(Employee::getDataId, dataId));
            if (employee == null) {
                throw new ServiceException("员工不存在");
            }
            // 前置条件与新日期算法都在方案服务里，失败时不进入事务
            PostponePlan plan = schemeService.calculatePostpone(dataId, body.getNewRegularDate());
            AuthUser user = AuthUtil.getUser();
            String operatorId = user == null ? null : String.valueOf(user.getId());
            String operatorName = user == null ? null
                    : (StrUtil.isNotBlank(user.getNickname()) ? user.getNickname() : user.getAccount());

            Boolean reset = transactionTemplate.execute(status ->
                    applyPostpone(dataId, employee, plan, operatorId, operatorName));
            PostponeResultVO result = new PostponeResultVO();
            result.setExpectedRegularDate(plan.getExpectedRegularDate());
            result.setApplyDate(plan.getApplyDate());
            result.setVerifyDate(plan.getVerifyDate());
            result.setResultConfirmReset(Boolean.TRUE.equals(reset));
            return result;
        } finally {
            LockUtil.unlock(lockKey);
        }
    }

    /**
     * 在一个事务里落库；返回 null 表示事务回滚
     */
    private Boolean applyPostpone(String dataId, Employee employee, PostponePlan plan,
                                  String operatorId, String operatorName) {
        boolean resetEnabled = properties.isResetEnabled();
        int aiSummaryStatus = ObjUtil.equals(employee.getAiEvalEnabled(), IntConst.ONE)
                ? AiSummaryStatusEnum.NOT_SUMMARIZED.getCode()
                : AiSummaryStatusEnum.NOT_REQUIRED.getCode();
        if (!employeeService.applyPostpone(employee, plan, aiSummaryStatus, resetEnabled)) {
            throw new ServiceException("档案已被并发更新，请刷新后重试");
        }
        boolean reset = nodeService.applyPostpone(dataId, plan.getNodes(),
                operatorId, operatorName, resetEnabled);
        if (resetEnabled) {
            standardStateService.resetToPending(dataId);
        }
        return reset;
    }
}
