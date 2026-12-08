package com.epm.probation.api.vo;

import com.epm.probation.api.enums.AiResultEnum;
import com.epm.probation.api.enums.ConsistencyEnum;
import com.epm.probation.api.enums.FlowStatusEnum;
import com.epm.probation.api.enums.ProbationStatusEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 我的试用期（首屏）
 *
 * <p>文案由服务端生成：需求 6.4(2) 的四种组合与「提前 N 天」都要读方案配置，
 * 前端自己拼会漏掉实习生分支，且文案里的日期格式需要与移动端保持一致。
 */
@Data
public class MyProbationVO {

    @Schema(description = "数据ID")
    private String dataId;

    @Schema(description = "员工ID")
    private String empId;

    @Schema(description = "员工姓名")
    private String empName;

    @Schema(description = "试用期状态")
    private ProbationStatusEnum probationStatus;

    @Schema(description = "试用期状态名称")
    private String probationStatusName;

    @Schema(description = "流程状态")
    private FlowStatusEnum flowStatus;

    @Schema(description = "流程状态名称")
    private String flowStatusName;

    @Schema(description = "方案类型")
    private SchemeTypeEnum schemeType;

    @Schema(description = "方案类型名称")
    private String schemeTypeName;

    @Schema(description = "方案名称")
    private String schemeName;

    @Schema(description = "AI 评估结果")
    private AiResultEnum aiResult;

    @Schema(description = "AI 建议与实际结论一致性（派生字段）")
    private ConsistencyEnum consistency;

    @Schema(description = "预计转正日期")
    private LocalDate expectedRegularDate;

    @Schema(description = "提前发起天数")
    private Integer applyDays;

    @Schema(description = "首屏文案")
    private String tip;

    @Schema(description = "可见 tab：STANDARD 转正标准 / ASSESS 试用期评估 / MENTOR 带教计划 / STORE 门店学习")
    private List<String> tabs;

    @Schema(description = "默认选中 tab")
    private String defaultTab;

    @Schema(description = "事项列表")
    private List<MyItemVO> items;

    /**
     * 转正标准 tab 数据（按方案标准顺序，附带达成状态）
     */
    private List<MyStandardVO> standards;
}
