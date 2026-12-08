package com.epm.probation.biz.controller;

import com.epm.common.core.http.R;
import com.epm.probation.api.constant.OpenApiConst;
import com.epm.probation.api.dto.RegularCheckResult;
import com.epm.probation.api.dto.open.RegularCheckDTO;
import com.epm.probation.biz.service.IRegularCheckService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 开放接口 - 转正校验
 *
 * <p>供基座转正申请、人员调动、离职办理三个入口调用。只读，不加锁。
 */
@RestController
@AllArgsConstructor
@RequestMapping(OpenApiConst.REGULAR_CHECK_PATH)
@Tag(name = "开放接口-转正校验", description = "基座三入口调用，判断是否放行自行发起")
public class OpenRegularCheckController {

    private final IRegularCheckService checkService;

    @PostMapping
    @Operation(summary = "转正校验")
    public R<Map<String, Object>> check(@RequestBody @Valid RegularCheckDTO body) {
        RegularCheckResult result = checkService.check(body);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("pass", result.pass());
        data.put("reason", result.reason());
        return R.data(data);
    }
}
