package com.epm.probation.api.dto.query;

import com.epm.common.jdbc.provider.Query;
import com.epm.probation.api.enums.SchemeTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 方案分页查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SchemeQuery extends Query {

    @Schema(description = "方案名称，模糊匹配")
    private String schemeName;

    @Schema(description = "方案类型：PROBATION / INTERN")
    private SchemeTypeEnum schemeType;

    @Schema(description = "状态 1启用 0停用")
    private Integer status;
}
