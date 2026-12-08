package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.probation.api.dto.StandardAchieveResult;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.api.vo.SchemeVO;
import com.epm.probation.biz.domain.StandardAchieveJudge;
import com.epm.probation.biz.service.IAssessmentService;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.ISchemeService;
import com.epm.probation.biz.service.IStandardEvaluationService;
import com.epm.probation.biz.service.IStandardStateService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 转正标准状态与 AI 评估结果服务实现
 */
@AllArgsConstructor
@Service
public class StandardEvaluationServiceImpl implements IStandardEvaluationService {

    private final IEmployeeService employeeService;
    private final ISchemeService schemeService;
    private final IAssessmentService assessmentService;
    private final IStandardStateService standardStateService;

    @Override
    public StandardAchieveResult evaluate(String dataId) {
        Employee employee = employeeService.getOne(Wrappers.<Employee>lambdaQuery().eq(Employee::getDataId, dataId));
        if (employee == null || employee.getSchemeId() == null) {
            return null;
        }
        SchemeVO scheme = schemeService.detail(employee.getSchemeId());
        if (scheme == null) {
            return null;
        }
        List<EmpMetricValue> values = assessmentService.values(dataId);
        Map<String, EmpMetricValue> valueMap = new HashMap<>();
        for (EmpMetricValue value : values) {
            valueMap.put(value.getMetricCode(), value);
        }
        StandardAchieveResult result = StandardAchieveJudge.judge(scheme.getStandards(), valueMap);
        standardStateService.replace(dataId, result);
        employeeService.markAiResult(dataId, result.aiResult().getCode());
        return result;
    }
}
