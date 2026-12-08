package com.epm.probation.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.epm.common.core.http.R;
import com.epm.common.security.annotation.PreAuthorize;
import com.epm.probation.api.dto.SchemeDTO;
import com.epm.probation.api.dto.query.SchemeQuery;
import com.epm.probation.api.vo.SchemeVO;
import com.epm.probation.biz.service.ISchemeService;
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
 * 试用期方案配置接口
 *
 * <p>任意 PUT 都等于发布一个新版本，没有「保存草稿」这种中间态。
 */
@RestController
@AllArgsConstructor
@RequestMapping("/config/schemes")
@Tag(name = "试用期方案", description = "试用期方案配置接口")
public class SchemeController {

    private final ISchemeService service;

    @GetMapping
    @PreAuthorize("scheme:manage")
    @Operation(summary = "方案-分页列表", description = "只返回当前版，不含子表明细")
    public R<IPage<SchemeVO>> pageList(SchemeQuery query) {
        return R.data(service.pageList(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("scheme:manage")
    @Operation(summary = "方案-详情", description = "含适用人群、节点时间、转正标准、流程传值")
    public R<SchemeVO> detail(@PathVariable Long id) {
        return R.data(service.detail(id));
    }

    @PostMapping
    @PreAuthorize("scheme:manage")
    @Operation(summary = "方案-新增", description = "创建第 1 版")
    public R<String> create(@RequestBody @Valid SchemeDTO body) {
        body.setId(null);
        return service.save(body) ? R.success("新增成功") : R.fail("新增失败");
    }

    @PutMapping("/{id}")
    @PreAuthorize("scheme:manage")
    @Operation(summary = "方案-修改", description = "发布新版本，历史版本保留")
    public R<String> update(@PathVariable Long id, @RequestBody @Valid SchemeDTO body) {
        // id 以路径为准：请求体里的 id 若被篡改，会去改另一条方案的历史
        body.setId(id);
        return service.save(body) ? R.success("修改成功") : R.fail("修改失败");
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("scheme:manage")
    @Operation(summary = "方案-启用/停用", description = "停用不影响已匹配员工")
    public R<String> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        return service.updateStatus(id, status) ? R.success("操作成功") : R.fail("操作失败");
    }

    @DeleteMapping
    @PreAuthorize("scheme:manage")
    @Operation(summary = "方案-删除", description = "支持批量，被员工引用时拒绝删除")
    public R<String> deleted(@RequestParam List<Long> ids) {
        return service.deleted(ids) ? R.success("删除成功") : R.fail("删除失败");
    }
}
