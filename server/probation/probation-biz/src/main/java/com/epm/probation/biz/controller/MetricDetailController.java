package com.epm.probation.biz.controller;

import com.epm.common.core.http.R;
import com.epm.common.security.annotation.PreAuthorize;
import com.epm.probation.api.dto.query.MetricDetailQuery;
import com.epm.probation.api.vo.MetricColumnVO;
import com.epm.probation.api.vo.MetricDetailPageVO;
import com.epm.probation.biz.service.IMetricDetailService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端 - 考核数据明细
 */
@RestController
@AllArgsConstructor
@RequestMapping("/admin/v1/probation/metric-details")
@Tag(name = "管理端-考核数据明细", description = "方案必选，按方案动态生成列")
public class MetricDetailController {

    private final IMetricDetailService detailService;

    @GetMapping
    @PreAuthorize("probation:metric")
    @Operation(summary = "考核数据明细分页")
    public R<MetricDetailPageVO> page(MetricDetailQuery query) {
        return R.data(detailService.page(query));
    }

    @GetMapping("/columns")
    @PreAuthorize("probation:metric")
    @Operation(summary = "指定方案的动态列")
    public R<List<MetricColumnVO>> columns(@RequestParam("schemeId") Long schemeId) {
        return R.data(detailService.columns(schemeId));
    }
}
