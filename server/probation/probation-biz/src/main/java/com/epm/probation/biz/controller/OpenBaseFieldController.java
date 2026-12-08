package com.epm.probation.biz.controller;

import com.epm.common.core.http.R;
import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.constant.OpenApiConst;
import com.epm.probation.api.dto.open.BaseFieldSyncDTO;
import com.epm.probation.api.vo.BaseFieldSyncVO;
import com.epm.probation.biz.service.IBaseFieldService;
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
 * 开放接口 - 基座字段字典
 *
 * <p>基座侧未提供字段字典查询接口（QD-13）时，用这个入站接口顶替：基座按此契约推送，
 * 本地联调也可以用同一份报文模拟。契约一旦定下，后续无论改成拉取还是保持推送，
 * 落库入口都是 {@link IBaseFieldService#sync}，只换传输层。
 *
 * <p>鉴权在 {@code OpenApiSignFilter}，这里不加 {@code @PreAuthorize}——开放接口没有用户会话。
 */
@RestController
@AllArgsConstructor
@RequestMapping(OpenApiConst.BASE_FIELD_PATH)
@Tag(name = "开放接口-基座字段字典", description = "基座推送转正表单字段，全量覆盖")
public class OpenBaseFieldController {

    private final IBaseFieldService service;

    @PostMapping("/sync")
    @Operation(summary = "字段字典-全量同步",
            description = "报文即快照：逐条 upsert，未出现的既有字段置为停用（不删除）。空报文会被拒绝")
    public R<BaseFieldSyncVO> sync(@RequestHeader(value = OpenApiConst.HEADER_REQUEST_ID, required = false) String requestId,
                                   @RequestBody @Valid BaseFieldSyncDTO body) {
        if (StrUtil.isNotBlank(requestId)) {
            body.setRequestId(requestId);
        }
        return R.data(service.sync(body), "同步完成");
    }
}
