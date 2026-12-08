package com.epm.probation.biz.controller;

import com.epm.common.core.http.R;
import com.epm.common.security.annotation.PreAuthorize;
import com.epm.probation.api.dto.FlowLaunchResult;
import com.epm.probation.biz.service.IEmployeeLaunchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端 - 转正发起
 */
@RestController
@AllArgsConstructor
@RequestMapping("/admin/v1/employee-launches")
@Tag(name = "管理端-转正发起", description = "手动发起/重新发起转正流程")
public class EmployeeLaunchController {

    private final IEmployeeLaunchService launchService;

    @PostMapping("/{dataId}")
    @PreAuthorize("probation:launch")
    @Operation(summary = "发起转正",
            description = "重新发起时若基座已有单据，将更新原单据；前端需先二次确认")
    public R<FlowLaunchResult> launch(@PathVariable("dataId") String dataId) {
        FlowLaunchResult result = launchService.launch(dataId, true);
        if (result == null) {
            return R.fail("当前状态不允许发起转正");
        }
        return result.success() ? R.data(result, "发起成功") : R.fail(result.message());
    }
}
