package com.epm.probation.biz.controller;

import com.epm.common.core.http.R;
import com.epm.probation.api.constant.OpenApiConst;
import com.epm.probation.api.dto.open.FlowCallbackDTO;
import com.epm.probation.biz.service.IFlowCallbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 开放接口 - 转正状态回传
 *
 * <p>鉴权在 {@code OpenApiSignFilter}；定位不到档案也返回成功，避免基座重推循环。
 */
@RestController
@AllArgsConstructor
@RequestMapping(OpenApiConst.FLOW_CALLBACK_PATH)
@Tag(name = "开放接口-转正状态回传", description = "基座回传单据状态与编码")
public class OpenFlowCallbackController {

    private final IFlowCallbackService callbackService;

    @PostMapping("/callback")
    @Operation(summary = "转正单据状态回传")
    public R<Void> callback(@RequestBody @Valid FlowCallbackDTO body) {
        callbackService.handle(body);
        return R.success();
    }
}
