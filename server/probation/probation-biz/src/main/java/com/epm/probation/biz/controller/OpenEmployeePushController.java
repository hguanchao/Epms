package com.epm.probation.biz.controller;

import com.epm.common.core.http.R;
import com.epm.probation.api.constant.OpenApiConst;
import com.epm.probation.api.dto.open.EmployeePushDTO;
import com.epm.probation.api.vo.PushAcceptVO;
import com.epm.probation.biz.service.IEmployeePushService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 开放接口 - 任职数据推送
 *
 * <p>基座任职变更即推最新一条；幂等键是 {@code assignRecordId}，重推不会产生重复档案。
 * 鉴权在 {@code OpenApiSignFilter}，这里不加 {@code @PreAuthorize}——开放接口没有用户会话。
 */
@RestController
@AllArgsConstructor
@RequestMapping(OpenApiConst.EMPLOYEE_PATH)
@Tag(name = "开放接口-任职推送", description = "基座推送任职数据，驱动试用期建档与状态判断")
public class OpenEmployeePushController {

    private final IEmployeePushService service;

    @PostMapping("/push")
    @Operation(summary = "任职数据-推送",
            description = "同一任职记录重复推送幂等；转正后离职判已通过；无在册记录且不满足条件时不建档")
    public R<PushAcceptVO> push(@RequestHeader(value = OpenApiConst.HEADER_REQUEST_ID, required = false) String requestId,
                                @RequestBody @Valid EmployeePushDTO body) {
        return R.data(service.accept(body, requestId), "已受理");
    }
}
