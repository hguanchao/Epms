package com.epm.probation.biz.controller;

import com.epm.common.core.http.R;
import com.epm.probation.api.dto.MockStaffSyncDTO;
import com.epm.probation.biz.service.IStaffSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 模拟基座员工同步（仅测试/联调环境）
 *
 * <p>默认关闭，需显式设置 {@code epm.staff.mock-enabled=true}。写入 ep_staff 后，
 * 催办邮件即可按执行人工号取到邮箱。
 */
@RestController
@AllArgsConstructor
@RequestMapping("/internal/mock/staff")
@ConditionalOnProperty(name = "epm.staff.mock-enabled", havingValue = "true")
@Tag(name = "模拟员工同步", description = "测试环境灌员工副本（含邮箱）")
public class MockStaffSyncController {

    private final IStaffSyncService staffSyncService;

    @PostMapping("/sync")
    @Operation(summary = "同步员工副本", description = "按 empId upsert，含邮箱")
    public R<Integer> sync(@RequestBody MockStaffSyncDTO body) {
        return R.data(staffSyncService.sync(body));
    }
}
