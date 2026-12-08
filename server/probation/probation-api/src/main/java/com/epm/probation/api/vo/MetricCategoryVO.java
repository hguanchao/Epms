package com.epm.probation.api.vo;

import com.epm.common.core.model.node.TreeNode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 指标分类树节点
 *
 * <p>继承 {@code TreeNode} 以便和平台其他树形结构保持同一套序列化约定：
 * id 按字符串输出、children 为空时不返回。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MetricCategoryVO extends TreeNode {

    @Schema(description = "分类名称")
    private String categoryName;

    @Schema(description = "层级，根=1")
    private Integer level;

    @Schema(description = "同级排序")
    private Integer sortNo;

    @Schema(description = "状态 1启用 0停用")
    private Integer status;
}
