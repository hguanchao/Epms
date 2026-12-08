package com.epm.probation.api.vo;

import com.epm.probation.api.enums.ItemStatusEnum;
import com.epm.probation.api.enums.ItemTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 我的事项
 *
 * <p>时间轴的起止取自该事项下环节的最早开始、最晚截止；
 * 没有环节时为空，前端按「待配置」展示。
 */
@Data
public class MyItemVO {

    @Schema(description = "事项主键")
    private Long id;

    @Schema(description = "事项类型")
    private ItemTypeEnum itemType;

    @Schema(description = "事项类型名称")
    private String itemTypeName;

    @Schema(description = "事项状态")
    private ItemStatusEnum itemStatus;

    @Schema(description = "事项状态名称")
    private String itemStatusName;

    @Schema(description = "开始日期（取环节最早开始）")
    private LocalDate startDate;

    @Schema(description = "截止日期（取环节最晚截止）")
    private LocalDate endDate;

    @Schema(description = "执行人名称，去重")
    private List<String> executorNames;

    @Schema(description = "环节列表，按顺序")
    private List<NodeVO> nodes;
}
