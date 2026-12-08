package com.epm.probation.api.vo;

import com.epm.probation.api.enums.ScopeTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 适用人群条件
 */
@Data
public class SchemeScopeVO {

    @Schema(description = "条件类型")
    private ScopeTypeEnum scopeType;

    @Schema(description = "条件类型名称")
    private String scopeTypeName;

    @Schema(description = "取值；部门/岗位为业务 id，类别/职等为码值")
    private List<String> values;

    @Schema(description = "取值名称；部门与岗位由前端按已加载的组织树/岗位表解析，此处为空")
    private List<String> valueNames;
}
