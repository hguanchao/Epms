package com.epm.probation.api.dto.adjust;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 单项考核数据调整
 *
 * <p>{@code value=null} 或空串表示清空置空，不是「不调整」——不调整的行不该出现在这里。
 */
@Data
public class MetricAdjustItemDTO {

    @Schema(description = "考核数据编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String metricCode;

    @Schema(description = "调整后的值；数值类传数字串，文本类传文本，空值表示置空")
    private String value;
}
