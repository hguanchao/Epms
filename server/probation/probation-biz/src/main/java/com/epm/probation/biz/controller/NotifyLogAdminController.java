package com.epm.probation.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.epm.common.core.http.R;
import com.epm.common.security.annotation.PreAuthorize;
import com.epm.probation.api.dto.query.NotifyLogQuery;
import com.epm.probation.api.vo.NotifyLogVO;
import com.epm.probation.biz.adapter.NotifyResult;
import com.epm.probation.biz.service.INotifyAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 通知记录管理端接口
 */
@RestController
@AllArgsConstructor
@RequestMapping("/admin/v1/probation/notify-logs")
@Tag(name = "通知记录", description = "通知投递日志查询与人工重投")
public class NotifyLogAdminController {

    private final INotifyAdminService notifyAdminService;

    @GetMapping
    @PreAuthorize("probation:notify")
    @Operation(summary = "通知日志分页", description = "按类型/状态/接收人/业务日期筛选")
    public R<IPage<NotifyLogVO>> page(NotifyLogQuery query) {
        return R.data(notifyAdminService.page(query));
    }

    @PostMapping("/{id}/retry")
    @PreAuthorize("probation:notify")
    @Operation(summary = "人工重投", description = "仅失败待重试/死信可重投，成功记录拒绝")
    public R<Boolean> retry(@PathVariable Long id) {
        NotifyResult result = notifyAdminService.retry(id);
        if (!result.success()) {
            return R.fail("重投失败：" + result.failReason());
        }
        return R.data(true);
    }
}
