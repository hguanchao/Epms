package com.epm.probation.biz.controller;

import com.epm.common.core.http.R;
import com.epm.common.security.annotation.PreAuthorize;
import com.epm.probation.api.vo.BaseFieldVO;
import com.epm.probation.biz.service.IBaseFieldService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 基座表单字段接口
 *
 * <p>只读：字段由基座维护，供方案「流程传值」下拉使用。
 */
@RestController
@AllArgsConstructor
@RequestMapping("/config/base-fields")
@Tag(name = "基座表单字段", description = "流程传值的字段下拉")
public class BaseFieldController {

    private final IBaseFieldService service;

    @GetMapping
    @PreAuthorize("scheme:manage")
    @Operation(summary = "字段-下拉列表", description = "只返回启用状态，按排序号升序")
    public R<List<BaseFieldVO>> list() {
        return R.data(service.listEnabled());
    }
}
