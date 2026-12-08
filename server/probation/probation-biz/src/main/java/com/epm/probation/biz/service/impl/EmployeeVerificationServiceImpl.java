package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.utils.JsonUtil;
import com.epm.probation.api.dto.VerifyDetail;
import com.epm.probation.api.dto.VerifyOutcome;
import com.epm.probation.api.entity.EmpKeyMetric;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.biz.domain.MetricCompletenessChecker;
import com.epm.probation.biz.mapper.EmpKeyMetricMapper;
import com.epm.probation.biz.mapper.EmpMetricValueMapper;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IEmployeeVerificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 考核数据完整性校验实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeVerificationServiceImpl implements IEmployeeVerificationService {

    private final IEmployeeService employeeService;

    private final EmpKeyMetricMapper keyMetricMapper;

    private final EmpMetricValueMapper valueMapper;

    @Override
    public VerifyOutcome verify(String dataId) {
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery()
                .eq(Employee::getDataId, dataId));
        if (employee == null) {
            return null;
        }
        boolean withMetric = IntConst.ONE.equals(employee.getAssessRequired());
        List<EmpKeyMetric> keyMetrics = keyMetricMapper.selectList(Wrappers.<EmpKeyMetric>lambdaQuery()
                .eq(EmpKeyMetric::getDataId, dataId));
        Map<String, EmpMetricValue> values = valueMapper.selectList(
                        Wrappers.<EmpMetricValue>lambdaQuery().eq(EmpMetricValue::getDataId, dataId))
                .stream().collect(Collectors.toMap(EmpMetricValue::getMetricCode, Function.identity(),
                        (a, b) -> a));
        VerifyOutcome outcome = MetricCompletenessChecker.check(keyMetrics, values, withMetric);

        VerifyDetail detail = new VerifyDetail();
        detail.setMetric(outcome.metric());
        detail.setStandard(outcome.standard());
        detail.setMissingMetricCodes(outcome.missingMetricCodes());
        detail.setMissingStandardCodes(outcome.missingStandardCodes());
        employeeService.markVerified(dataId, outcome.overall().getCode(), JsonUtil.toJson(detail));
        return outcome;
    }

    @Override
    public String blockMessage(String dataId) {
        VerifyOutcome outcome = verify(dataId);
        return outcome == null ? null : outcome.blockMessage();
    }

    @Override
    public void reset(String dataId) {
        employeeService.resetVerify(dataId);
    }
}
