package com.epm.probation.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 模拟参才渠道推送报文（仅测试环境开启）
 */
@Data
public class MockParticipantPushDTO {

    @Schema(description = "批次号；为空时服务端生成")
    private String batchNo;

    @Schema(description = "业务日期；为空取当天")
    private LocalDate bizDate;

    @Schema(description = "指标记录", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Record> records;

    /**
     * 单条指标记录
     */
    @Data
    public static class Record {

        @Schema(description = "基座员工ID", requiredMode = Schema.RequiredMode.REQUIRED)
        private String empId;

        @Schema(description = "指标编码（ep_metric_dict.metric_code）", requiredMode = Schema.RequiredMode.REQUIRED)
        private String metricCode;

        @Schema(description = "数值值；文本指标留空")
        private BigDecimal numValue;

        @Schema(description = "文本值")
        private String textValue;

        @Schema(description = "是否剔除（不考核）")
        private Boolean excluded = false;
    }
}
