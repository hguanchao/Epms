package com.epm.probation.biz.controller;

import com.epm.common.core.http.R;
import com.epm.common.security.annotation.PreAuthorize;
import com.epm.probation.api.dto.TemplateCategoryDTO;
import com.epm.probation.api.vo.TemplateCategoryVO;
import com.epm.probation.biz.service.ITemplateCategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 模板分类接口
 *
 * <p>分类总量在几十条量级，列表一次返回整棵树，不分页。
 */
@RestController
@AllArgsConstructor
@RequestMapping("/config/template-categories")
@Tag(name = "模板分类", description = "试用期模板分类接口")
public class TemplateCategoryController {

    private final ITemplateCategoryService service;

    @GetMapping
    @PreAuthorize("template:category")
    @Operation(summary = "分类-树形列表", description = "一次返回整棵树")
    public R<List<TemplateCategoryVO>> treeList() {
        return R.data(service.treeList());
    }

    @PostMapping
    @PreAuthorize("template:category")
    @Operation(summary = "分类-新增")
    public R<String> create(@RequestBody @Valid TemplateCategoryDTO body) {
        body.setId(null);
        return service.save(body) ? R.success("新增成功") : R.fail("新增失败");
    }

    @PutMapping
    @PreAuthorize("template:category")
    @Operation(summary = "分类-修改", description = "不支持修改上级分类")
    public R<String> update(@RequestBody @Valid TemplateCategoryDTO body) {
        return service.save(body) ? R.success("修改成功") : R.fail("修改失败");
    }

    @DeleteMapping
    @PreAuthorize("template:category")
    @Operation(summary = "分类-删除", description = "存在子分类或已挂模板时拒绝删除")
    public R<String> deleted(@RequestParam List<Long> ids) {
        return service.deleted(ids) ? R.success("删除成功") : R.fail("删除失败");
    }
}
