package com.epm.probation.api.dto;

import com.epm.probation.api.enums.ScopeTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 适用人群条件入参
 *
 * <p>取值统一用字符串数组：部门/岗位是业务 id，类别/职等是码值，
 * 序列化后都能放进同一列，避免为每种类型建一张子表。
 */
@Data
public class SchemeScopeDTO {

    @Schema(description = "条件类型：DEPT / EXCLUDE_DEPT / DEPT_CATEGORY / POST / JOB_LEVEL / ADMIN_TYPE / TRAINEE_TYPE")
    @NotNull(message = "适用人群条件类型不能为空")
    private ScopeTypeEnum scopeType;

    @Schema(description = "取值数组；职等传 1~14")
    @NotEmpty(message = "适用人群条件不能为空")
    private List<String> values;
}
