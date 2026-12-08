package com.epm.probation.api.dto;

import com.epm.probation.api.enums.VerifyStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 考核数据校验明细
 *
 * <p>存进 {@code ep_employee.verify_detail} 的 JSON：字段存状态，明细给出缺失的数据编码，
 * 供发起前生成「请先完善试用期评估考核数据」这类定向提示，而不是笼统的「数据异常」。
 */
@Data
public class VerifyDetail {

    @Schema(description = "指标类校验结果")
    private VerifyStatusEnum metric;

    @Schema(description = "标准类校验结果")
    private VerifyStatusEnum standard;

    @Schema(description = "指标类缺失的数据编码")
    private List<String> missingMetricCodes;

    @Schema(description = "标准类缺失的数据编码")
    private List<String> missingStandardCodes;
}
