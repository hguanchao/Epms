package com.epm.probation.api.vo;

import com.epm.common.core.model.node.TreeNode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 模板分类树节点
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TemplateCategoryVO extends TreeNode {

    @Schema(description = "分类名称")
    private String categoryName;

    @Schema(description = "层级，根=1")
    private Integer level;

    @Schema(description = "同级排序")
    private Integer sortNo;

    @Schema(description = "状态 1启用 0停用")
    private Integer status;
}
