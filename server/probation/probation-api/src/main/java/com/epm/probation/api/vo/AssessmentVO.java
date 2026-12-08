package com.epm.probation.api.vo;

import com.epm.probation.api.enums.SchemeTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 试用期评估详情
 *
 * <p>一张表 + 一条时间轴：{@code projects} 对应 8 列评估表（项目分组），
 * {@code records} 对应流程记录。{@code completed=true} 时标题右侧显示「已完成」，
 * 否则显示 {@code currentNodeName}。
 */
@Data
public class AssessmentVO {

    @Schema(description = "数据ID")
    private String dataId;

    @Schema(description = "标题：新员工试用期目标评估 / 实习生考核期目标评估")
    private String title;

    @Schema(description = "当前环节名称，全部完成时为「已完成」")
    private String currentNodeName;

    @Schema(description = "环节是否全部完成/终止")
    private Boolean completed;

    @Schema(description = "评估得分（最终得分），未出分为空")
    private BigDecimal finalScore;

    @Schema(description = "方案类型")
    private SchemeTypeEnum schemeType;

    @Schema(description = "方案类型名称")
    private String schemeTypeName;

    @Schema(description = "环节列表")
    private List<NodeVO> nodes;

    @Schema(description = "评估表项目分组")
    private List<AssessmentProjectVO> projects;

    @Schema(description = "流程记录，按时间倒序")
    private List<NodeRecordVO> records;
}
