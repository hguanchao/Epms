package com.epm.probation.biz.controller;

import com.epm.common.core.http.R;
import com.epm.common.security.annotation.PreAuthorize;
import com.epm.probation.api.dto.query.DepartmentStatsQuery;
import com.epm.probation.api.vo.DepartmentStatsVO;
import com.epm.probation.biz.service.IDepartmentStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端 - 部门情况统计
 */
@RestController
@AllArgsConstructor
@RequestMapping("/admin/v1/probation")
@Tag(name = "管理端-部门情况", description = "树形统计，父级含子部门数据")
public class DepartmentStatsController {

    private final IDepartmentStatsService statsService;

    @GetMapping("/departments")
    @PreAuthorize("probation:dept")
    @Operation(summary = "部门情况树形统计", description = "默认近3个月；父级累加子部门数据")
    public R<List<DepartmentStatsVO>> stats(DepartmentStatsQuery query) {
        return R.data(statsService.stats(query));
    }
}
