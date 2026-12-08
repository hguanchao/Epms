package com.epm.probation.biz.service.impl;

import com.epm.common.core.exception.ServiceException;
import com.epm.probation.api.dto.adjust.BatchSchemeAdjustDTO;
import com.epm.probation.api.vo.BatchAdjustFailureVO;
import com.epm.probation.api.vo.BatchAdjustResultVO;
import com.epm.probation.biz.domain.BatchAdjustValidator;
import com.epm.probation.biz.domain.BatchAdjustValidator.Validation;
import com.epm.probation.biz.service.IEmployeeDataScopeService;
import com.epm.probation.biz.service.IEmployeeSchemeAdjustService;
import com.epm.probation.biz.service.IEmployeeSchemeService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/**
 * 批量方案调整实现
 *
 * <p>权限与数据范围整单校验（越权直接拒绝，不给失败明细）；业务状态校验逐条执行，
 * 单条失败不影响其他员工。每条的重置与重建由方案服务自己的事务保证。
 */
@AllArgsConstructor
@Service
public class EmployeeSchemeAdjustServiceImpl implements IEmployeeSchemeAdjustService {

    /**
     * 单次批量上限
     */
    private static final int MAX_SIZE = 200;

    private final IEmployeeDataScopeService dataScopeService;

    private final IEmployeeSchemeService schemeService;

    @Override
    public BatchAdjustResultVO rematch(BatchSchemeAdjustDTO body) {
        return execute(body == null ? null : body.getDataIds(), schemeService::rematch);
    }

    @Override
    public BatchAdjustResultVO assign(BatchSchemeAdjustDTO body) {
        if (body == null || body.getSchemeId() == null) {
            throw new ServiceException("请选择方案");
        }
        return execute(body.getDataIds(), dataId -> schemeService.assign(dataId, body.getSchemeId()));
    }

    private BatchAdjustResultVO execute(Collection<String> dataIds, Consumer<String> action) {
        Validation validation = BatchAdjustValidator.check(dataIds, MAX_SIZE);
        if (!validation.allowed()) {
            throw new ServiceException(validation.reason());
        }
        for (String dataId : validation.dataIds()) {
            if (!dataScopeService.canAccess(dataId)) {
                throw new ServiceException("无数据权限");
            }
        }

        List<BatchAdjustFailureVO> failures = new ArrayList<>();
        int success = 0;
        for (String dataId : validation.dataIds()) {
            try {
                action.accept(dataId);
                success++;
            } catch (ServiceException ex) {
                failures.add(new BatchAdjustFailureVO(dataId, ex.getMessage()));
            }
        }
        BatchAdjustResultVO result = new BatchAdjustResultVO();
        result.setTotal(validation.dataIds().size());
        result.setSuccess(success);
        result.setFailures(failures);
        return result;
    }
}
