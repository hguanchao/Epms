package com.epm.probation.api.dto.query;

import com.epm.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 模板分页查询条件
 *
 * <p>只查当前版：历史版本对用户不可见，列表出现同名多条会让人无法选择。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TemplateQuery extends Query {

    @Schema(description = "模板分类id")
    private Long categoryId;

    @Schema(description = "模板名称，模糊匹配")
    private String templateName;

    @Schema(description = "状态 1启用 0停用")
    private Integer status;
}
