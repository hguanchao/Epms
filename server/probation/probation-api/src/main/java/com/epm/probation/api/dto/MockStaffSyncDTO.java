package com.epm.probation.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 模拟基座员工同步报文（仅测试/联调环境）
 *
 * <p>真实基座员工同步契约未定，先用它灌 ep_staff（含邮箱），
 * 让催办邮件链路可端到端验证。
 */
@Data
public class MockStaffSyncDTO {

    @Schema(description = "员工记录", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Record> records;

    /**
     * 单条员工记录
     */
    @Data
    public static class Record {

        @Schema(description = "基座员工ID", requiredMode = Schema.RequiredMode.REQUIRED)
        private String empId;

        private String empName;

        private String deptId;

        private String deptName;

        private String positionName;

        @Schema(description = "邮箱，催办通知收件地址")
        private String email;

        private String hrbpId;

        private String hrbpName;

        @Schema(description = "1在职 0离职，默认1")
        private Integer status;
    }
}
