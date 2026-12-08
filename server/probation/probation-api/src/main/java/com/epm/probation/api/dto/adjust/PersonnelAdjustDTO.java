package com.epm.probation.api.dto.adjust;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 人员调整保存请求
 *
 * <p>{@code navigatorId=null} 表示不改领航员，空串表示清空；
 * {@code nodes} 为空表示不改环节执行人。两者都为空时整单拒绝。
 */
@Data
public class PersonnelAdjustDTO {

    @Schema(description = "新领航员的基座员工ID；null不改，空串清空")
    private String navigatorId;

    @Schema(description = "待改派的环节执行人")
    private List<NodeExecutorDTO> nodes;
}
