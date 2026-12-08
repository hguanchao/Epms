package com.epm.probation.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.epm.common.core.http.R;
import com.epm.common.security.annotation.PreAuthorize;
import com.epm.probation.api.dto.MetricDTO;
import com.epm.probation.api.dto.query.MetricQuery;
import com.epm.probation.api.vo.MetricVO;
import com.epm.probation.biz.service.IMetricService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * 指标配置接口
 *
 * <p>路径按设计 5.2 的配置类清单走 RESTful：列表 GET、新增 POST、修改 PUT、
 * 删除 DELETE。与系统域「全部 POST」的写法不同，但这是配置模块对前端的既定契约，
 * 不在这里混两套风格。
 *
 * <p>注意：任意 PUT 都等于发布一个新版本，没有「保存草稿」这种中间态。
 */
@RestController
@AllArgsConstructor
@RequestMapping("/config/metrics")
@Tag(name = "指标配置", description = "试用期指标配置接口")
public class MetricController {

    private final IMetricService service;

    @GetMapping
    @PreAuthorize("metric:manage")
    @Operation(summary = "指标-分页列表", description = "只返回当前版，不含规则明细")
    public R<IPage<MetricVO>> pageList(MetricQuery query) {
        return R.data(service.pageList(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("metric:manage")
    @Operation(summary = "指标-详情", description = "含得分规则与评分标准文案")
    public R<MetricVO> detail(@PathVariable Long id) {
        return R.data(service.detail(id));
    }

    @PostMapping
    @PreAuthorize("metric:manage")
    @Operation(summary = "指标-新增", description = "创建第 1 版")
    public R<String> create(@RequestBody @Valid MetricDTO body) {
        body.setId(null);
        return service.save(body) ? R.success("新增成功") : R.fail("新增失败");
    }

    @PutMapping("/{id}")
    @PreAuthorize("metric:manage")
    @Operation(summary = "指标-修改", description = "发布新版本，历史版本保留")
    public R<String> update(@PathVariable Long id, @RequestBody @Valid MetricDTO body) {
        // id 以路径为准：请求体里的 id 若被篡改，会去改另一条指标的历史
        body.setId(id);
        return service.save(body) ? R.success("修改成功") : R.fail("修改失败");
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("metric:manage")
    @Operation(summary = "指标-启用/停用", description = "只作用于当前版")
    public R<String> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        return service.updateStatus(id, status) ? R.success("操作成功") : R.fail("操作失败");
    }

    @DeleteMapping
    @PreAuthorize("metric:manage")
    @Operation(summary = "指标-删除", description = "支持批量，被模板引用时拒绝删除")
    public R<String> deleted(@RequestParam List<Long> ids) {
        return service.deleted(ids) ? R.success("删除成功") : R.fail("删除失败");
    }
}
