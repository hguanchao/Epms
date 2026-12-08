package com.epm.probation.biz.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.epm.common.core.http.R;
import com.epm.common.security.annotation.PreAuthorize;
import com.epm.probation.api.dto.TemplateDTO;
import com.epm.probation.api.dto.query.TemplateQuery;
import com.epm.probation.api.vo.TemplateVO;
import com.epm.probation.biz.service.ITemplateService;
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
 * 评估模板配置接口
 *
 * <p>任意 PUT 都等于发布一个新版本，没有「保存草稿」这种中间态。
 */
@RestController
@AllArgsConstructor
@RequestMapping("/config/templates")
@Tag(name = "评估模板", description = "试用期评估模板配置接口")
public class TemplateController {

    private final ITemplateService service;

    @GetMapping
    @PreAuthorize("template:manage")
    @Operation(summary = "模板-分页列表", description = "只返回当前版，不含环节与指标明细")
    public R<IPage<TemplateVO>> pageList(TemplateQuery query) {
        return R.data(service.pageList(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("template:manage")
    @Operation(summary = "模板-详情", description = "含环节与评估内容")
    public R<TemplateVO> detail(@PathVariable Long id) {
        return R.data(service.detail(id));
    }

    @PostMapping
    @PreAuthorize("template:manage")
    @Operation(summary = "模板-新增", description = "创建第 1 版，默认添加目标确认与结果确认环节")
    public R<String> create(@RequestBody @Valid TemplateDTO body) {
        body.setId(null);
        return service.save(body) ? R.success("新增成功") : R.fail("新增失败");
    }

    @PutMapping("/{id}")
    @PreAuthorize("template:manage")
    @Operation(summary = "模板-修改", description = "发布新版本，历史版本保留")
    public R<String> update(@PathVariable Long id, @RequestBody @Valid TemplateDTO body) {
        // id 以路径为准：请求体里的 id 若被篡改，会去改另一条模板的历史
        body.setId(id);
        return service.save(body) ? R.success("修改成功") : R.fail("修改失败");
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("template:manage")
    @Operation(summary = "模板-启用/停用", description = "停用后方案无法引用，已引用不受影响")
    public R<String> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        return service.updateStatus(id, status) ? R.success("操作成功") : R.fail("操作失败");
    }

    @DeleteMapping
    @PreAuthorize("template:manage")
    @Operation(summary = "模板-删除", description = "支持批量，被方案引用时拒绝删除")
    public R<String> deleted(@RequestParam List<Long> ids) {
        return service.deleted(ids) ? R.success("删除成功") : R.fail("删除失败");
    }
}
