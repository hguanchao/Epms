package com.epm.probation.biz.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.http.R;
import com.epm.probation.api.dto.MockMetricRefreshDTO;
import com.epm.probation.api.dto.MockParticipantPushDTO;
import com.epm.probation.api.entity.Employee;
import com.epm.probation.biz.service.IEmployeeService;
import com.epm.probation.biz.service.IMetricDataUpdateService;
import com.epm.probation.biz.service.IParticipantPushService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 模拟参才渠道推送（仅测试/联调环境）
 *
 * <p>默认关闭，需显式设置 {@code epm.participant.mock-enabled=true} 才注册。
 * 推送落 ep_metric_push 后，02:00 考核数据更新或手动刷新即可取到推送值。
 */
@RestController
@AllArgsConstructor
@RequestMapping("/internal/mock/participant")
@ConditionalOnProperty(name = "epm.participant.mock-enabled", havingValue = "true")
@Tag(name = "模拟参才渠道", description = "测试环境推送指标数据，打通取数链路")
public class MockParticipantPushController {

    private final IParticipantPushService pushService;

    private final IEmployeeService employeeService;

    private final IMetricDataUpdateService metricDataUpdateService;

    @PostMapping("/push")
    @Operation(summary = "推送指标数据", description = "同日同员工同指标覆盖；剔除名单用 excluded=true")
    public R<Integer> push(@RequestBody MockParticipantPushDTO body) {
        return R.data(pushService.push(body));
    }

    @PostMapping("/refresh")
    @Operation(summary = "立即刷新考核数据", description = "推送后无需等 02:00 任务，按员工立即取数")
    public R<Integer> refresh(@RequestBody MockMetricRefreshDTO body) {
        if (body == null || body.getEmpIds() == null || body.getEmpIds().isEmpty()) {
            throw new ServiceException("员工ID不能为空");
        }
        List<Employee> employees = employeeService.list(Wrappers.<Employee>lambdaQuery()
                .in(Employee::getEmpId, body.getEmpIds())
                .eq(Employee::getProbationStatus, 1));
        if (employees.isEmpty()) {
            throw new ServiceException("未找到试用中的员工");
        }
        return R.data(metricDataUpdateService.update(employees));
    }
}
