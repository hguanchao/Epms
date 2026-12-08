package com.epm.probation.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.epm.common.core.http.R;
import com.epm.common.security.annotation.PreAuthorize;
import com.epm.probation.api.dto.adjust.BatchSchemeAdjustDTO;
import com.epm.probation.api.dto.adjust.MetricAdjustSaveDTO;
import com.epm.probation.api.dto.adjust.PersonnelAdjustDTO;
import com.epm.probation.api.dto.ExportCreateDTO;
import com.epm.probation.api.dto.UrgeDTO;
import com.epm.probation.api.dto.adjust.PostponeDTO;
import com.epm.probation.api.dto.query.EmployeeAdminQuery;
import com.epm.probation.api.vo.BatchAdjustResultVO;
import com.epm.probation.api.vo.EmployeeDetailVO;
import com.epm.probation.api.vo.EmployeeListVO;
import com.epm.probation.api.vo.UrgeResultVO;
import com.epm.probation.api.vo.MetricAdjustVO;
import com.epm.probation.api.vo.PostponeResultVO;
import com.epm.probation.api.vo.ProbationSummaryVO;
import com.epm.probation.api.vo.NavigatorNodeVO;
import com.epm.probation.api.vo.StaffOptionVO;
import com.epm.common.core.utils.JsonUtil;
import com.epm.probation.biz.service.ExportLimitException;
import com.epm.probation.biz.service.IEmployeeAdminQueryService;
import com.epm.probation.biz.service.IEmployeeAdjustmentService;
import com.epm.probation.biz.service.IEmployeePersonnelService;
import com.epm.probation.biz.service.IEmployeePostponeService;
import com.epm.probation.biz.service.IEmployeeSchemeAdjustService;
import com.epm.probation.biz.service.IEmployeeUrgeService;
import com.epm.probation.biz.service.IExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端 - 试用期管理查询
 *
 * <p>数据范围在服务层下推到 SQL，详情按 dataId 做对象级校验；
 * 功能权限用 {@code probation:view}，前端按钮隐藏不作为安全边界【设计 8.1】。
 */
@RestController
@AllArgsConstructor
@RequestMapping("/admin/v1/probation/employees")
@Tag(name = "管理端-试用期员工", description = "列表、指标卡与只读详情抽屉")
public class EmployeeAdminController {

    private final IEmployeeAdminQueryService queryService;
    private final IEmployeeAdjustmentService adjustmentService;
    private final IEmployeePersonnelService personnelService;
    private final IEmployeePostponeService postponeService;
    private final IEmployeeSchemeAdjustService schemeAdjustService;
    private final IEmployeeUrgeService urgeService;
    private final IExportService exportService;

    @GetMapping
    @PreAuthorize("probation:view")
    @Operation(summary = "员工列表", description = "4 tab + 13 项筛选，默认 30 条/页")
    public R<IPage<EmployeeListVO>> pageList(EmployeeAdminQuery query) {
        return R.data(queryService.pageList(query));
    }

    @GetMapping("/summary")
    @PreAuthorize("probation:view")
    @Operation(summary = "6 个指标卡", description = "与筛选无关，按数据范围全量统计")
    public R<ProbationSummaryVO> summary() {
        return R.data(queryService.summary());
    }

    @GetMapping("/{dataId}/detail")
    @PreAuthorize("probation:view")
    @Operation(summary = "详情抽屉", description = "基本信息 + 试用期信息 + 三个 tab；不可见返回空数据")
    public R<EmployeeDetailVO> detail(@PathVariable("dataId") String dataId) {
        // 一致性是派生字段，详情始终带回，由前端按进入的 tab 决定是否展示
        EmployeeDetailVO detail = queryService.detail(dataId, true);
        if (detail == null) {
            return R.fail("无数据权限");
        }
        return R.data(detail);
    }

    @GetMapping("/{dataId}/adjustments")
    @PreAuthorize("probation:data")
    @Operation(summary = "数据调整抽屉", description = "三类来源并集、分组排序；不可见或状态不允许时返回失败")
    public R<MetricAdjustVO> adjustments(@PathVariable("dataId") String dataId) {
        MetricAdjustVO data = adjustmentService.list(dataId);
        if (data == null) {
            return R.fail("无数据权限，或当前状态不允许数据调整");
        }
        return R.data(data);
    }

    @PutMapping("/{dataId}/adjustments")
    @PreAuthorize("probation:data")
    @Operation(summary = "保存数据调整", description = "整单校验，留审计日志并重置考核数据校验状态")
    public R<Boolean> saveAdjustments(@PathVariable("dataId") String dataId,
                                      @RequestBody MetricAdjustSaveDTO body) {
        adjustmentService.save(dataId, body);
        return R.data(true);
    }

    @GetMapping("/{dataId}/navigator/candidates")
    @PreAuthorize("probation:adjust")
    @Operation(summary = "人员调整候选人", description = "在职且部门在数据权限范围内，支持姓名或员工ID模糊匹配")
    public R<List<StaffOptionVO>> navigatorCandidates(@PathVariable("dataId") String dataId,
                                                      @RequestParam(value = "keyword", required = false) String keyword) {
        List<StaffOptionVO> candidates = personnelService.candidates(dataId, keyword);
        if (candidates == null) {
            return R.fail("无数据权限，或当前状态不允许人员调整");
        }
        return R.data(candidates);
    }

    @GetMapping("/{dataId}/navigator/nodes")
    @PreAuthorize("probation:adjust")
    @Operation(summary = "人员调整环节列表", description = "含可改派判定，口径与保存校验一致")
    public R<List<NavigatorNodeVO>> navigatorNodes(@PathVariable("dataId") String dataId) {
        List<NavigatorNodeVO> nodes = personnelService.listNodes(dataId);
        if (nodes == null) {
            return R.fail("无数据权限，或当前状态不允许人员调整");
        }
        return R.data(nodes);
    }

    @PostMapping("/{dataId}/navigator")
    @PreAuthorize("probation:adjust")
    @Operation(summary = "人员调整", description = "调整领航员与非终态环节执行人；整单校验后写入")
    public R<Boolean> adjustNavigator(@PathVariable("dataId") String dataId,
                                      @RequestBody PersonnelAdjustDTO body) {
        personnelService.adjust(dataId, body);
        return R.data(true);
    }

    @PostMapping("/{dataId}/postpone")
    @PreAuthorize("probation:postpone")
    @Operation(summary = "延期转正", description = "仅实习生通过考核期方案；重算日期并按清单重置新周期状态")
    public R<PostponeResultVO> postpone(@PathVariable("dataId") String dataId,
                                        @RequestBody PostponeDTO body) {
        return R.data(postponeService.postpone(dataId, body));
    }

    @PostMapping("/batch/rematch")
    @PreAuthorize("probation:scheme")
    @Operation(summary = "批量重新匹配", description = "清空关联字段与进度后按规则重匹配；逐条返回失败原因")
    public R<BatchAdjustResultVO> batchRematch(@RequestBody BatchSchemeAdjustDTO body) {
        return R.data(schemeAdjustService.rematch(body));
    }

    @PostMapping("/batch/assign")
    @PreAuthorize("probation:scheme")
    @Operation(summary = "批量指定方案", description = "仅启用且类型匹配的方案；逐条返回失败原因")
    public R<BatchAdjustResultVO> batchAssign(@RequestBody BatchSchemeAdjustDTO body) {
        return R.data(schemeAdjustService.assign(body));
    }

    @PostMapping("/batch/urge")
    @PreAuthorize("probation:urge")
    @Operation(summary = "批量催办", description = "按执行人汇总一条，覆盖其全部进行中/已超期环节")
    public R<UrgeResultVO> urge(@RequestBody UrgeDTO body) {
        return R.data(urgeService.urge(body));
    }

    @PostMapping("/export")
    @PreAuthorize("probation:export")
    @Operation(summary = "创建异步导出任务", description = "单用户并发上限2，超限返回错误码60001")
    public R<String> export(@RequestBody ExportCreateDTO body) {
        String queryJson = body == null || body.getQuery() == null
                ? "{}" : JsonUtil.toJson(body.getQuery());
        try {
            return R.data(exportService.create(body == null ? null : body.getExportType(),
                    queryJson, body == null ? null : body.getRequestId()));
        } catch (ExportLimitException ex) {
            return R.fail(60001, ex.getMessage());
        }
    }
}
