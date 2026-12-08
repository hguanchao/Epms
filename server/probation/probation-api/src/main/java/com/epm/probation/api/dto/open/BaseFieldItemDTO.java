package com.epm.probation.api.dto.open;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 基座字段字典同步条目
 *
 * <p>报文字段刻意不做注解校验：错误定位要落到「第 N 条」并一次返回全部问题，
 * 注解校验只会抛第一条，最终仍要 {@code BaseFieldSyncChecker} 再扫一遍。
 * 因此条目校验统一收在 checker 里，这里的注解只用于接口文档。
 */
@Data
public class BaseFieldItemDTO {

    @Schema(description = "基座字段标识，同步后按此值传参，≤64 字且不含空白")
    private String fieldKey;

    @Schema(description = "字段名称，界面展示，≤128 字")
    private String fieldName;

    @Schema(description = "数据类型：1数值 2文本 3日期")
    private Integer dataType;

    @Schema(description = "展示排序，不传按 0 处理")
    private Integer sortNo;

    @Schema(description = "状态：1启用 0停用，不传按 1 处理")
    private Integer status;
}
