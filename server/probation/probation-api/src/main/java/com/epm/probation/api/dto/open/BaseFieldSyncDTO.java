package com.epm.probation.api.dto.open;

import com.epm.probation.api.constant.OpenApiConst;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 基座字段字典同步入参
 *
 * <p>语义是**全量快照**而不是增量：报文里没有的历史字段会被置为停用（不物理删除，
 * 历史方案仍引用它的 {@code field_key}）。因此空报文等于「停用全部字段」，
 * 在 DTO 与业务层各拦一次，宁可拒绝也不让一次误推把流程传值的下拉清空。
 */
@Data
public class BaseFieldSyncDTO {

    @Schema(description = "请求追踪号；报文不传时取请求头 X-Request-Id")
    private String requestId;

    @Schema(description = "字段列表，全量覆盖，单次最多 500 条")
    @NotEmpty(message = "字段列表不能为空")
    @Size(max = OpenApiConst.MAX_BASE_FIELD_COUNT, message = "单次最多同步500个字段")
    private List<BaseFieldItemDTO> fields;
}
