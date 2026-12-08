package com.epm.probation.biz.controller;

import com.epm.common.core.http.R;
import com.epm.probation.api.vo.AssessmentVO;
import com.epm.probation.api.vo.MyItemVO;
import com.epm.probation.api.vo.MyProbationVO;
import com.epm.probation.biz.service.IEmployeeQueryService;
import com.epm.probation.biz.service.INodeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 员工端试用期接口
 *
 * <p>这里刻意不标注 {@code @PreAuthorize}：员工端没有 DHR 的按钮权限，
 * 安全边界是服务内的对象级校验（本人 / 环节执行人）。加一个权限码反而会把
 * 没配权限的普通员工整体挡在外面，且与「无权限展示空页面」的需求冲突。
 */
@RestController
@AllArgsConstructor
@RequestMapping("/app/v1")
@Tag(name = "员工端-我的试用期", description = "我的试用期、事项与评估详情")
public class AppProbationController {

    private final IEmployeeQueryService queryService;

    private final INodeService nodeService;

    @GetMapping("/my-probation")
    @Operation(summary = "我的试用期", description = "首屏文案、tab 显隐与事项；不满足展示条件时返回空")
    public R<MyProbationVO> myProbation() {
        return R.data(queryService.myProbation());
    }

    @GetMapping("/my-probation/items")
    @Operation(summary = "我的事项", description = "时间轴数据，含环节与执行人")
    public R<List<MyItemVO>> myItems() {
        return R.data(queryService.myItems());
    }

    @GetMapping("/assessment/{dataId}")
    @Operation(summary = "评估详情", description = "8 列评估表 + 流程记录；无权限时返回空")
    public R<AssessmentVO> assessment(@PathVariable String dataId) {
        return R.data(queryService.assessment(dataId));
    }

    @PostMapping("/assessment/{dataId}/nodes/{nodeId}/confirm")
    @Operation(summary = "确认环节", description = "确认目标/确认结果，服务端二次校验执行人与状态")
    public R<String> confirm(@PathVariable String dataId,
                             @PathVariable Long nodeId,
                             @RequestParam(required = false) String remark) {
        nodeService.confirm(nodeId, dataId, remark);
        return R.success("操作成功");
    }
}
