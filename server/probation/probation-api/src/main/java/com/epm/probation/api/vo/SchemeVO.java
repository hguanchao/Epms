package com.epm.probation.api.vo;

import com.epm.common.core.utils.DateUtil;
import com.epm.probation.api.enums.NavigatorModeEnum;
import com.epm.probation.api.enums.NavigatorTypeEnum;
import com.epm.probation.api.enums.SchemeTypeEnum;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 方案详情/列表项
 */
@Data
public class SchemeVO {

    @Schema(description = "方案id（当前版行id）")
    private Long id;

    @Schema(description = "方案稳定标识，跨版本不变")
    private String configKey;

    @Schema(description = "版本号")
    private Integer version;

    @Schema(description = "方案编码")
    private String schemeCode;

    @Schema(description = "方案名称")
    private String schemeName;

    @Schema(description = "说明")
    private String description;

    @Schema(description = "方案类型")
    private SchemeTypeEnum schemeType;

    @Schema(description = "方案类型名称")
    private String schemeTypeName;

    @Schema(description = "优先级")
    private Integer priority;

    @Schema(description = "状态 1启用 0停用")
    private Integer status;

    @Schema(description = "转正前 X 天发起申请")
    private Integer applyDays;

    @Schema(description = "实习生：入职后 N 个月通过考核期")
    private Integer passMonths;

    @Schema(description = "领航员分配方式")
    private NavigatorModeEnum navigatorMode;

    @Schema(description = "领航员分配方式名称")
    private String navigatorModeName;

    @Schema(description = "领航员类型")
    private NavigatorTypeEnum navigatorType;

    @Schema(description = "领航员类型名称")
    private String navigatorTypeName;

    @Schema(description = "指定人员ID")
    private String navigatorId;

    @Schema(description = "指定人员名称")
    private String navigatorName;

    @Schema(description = "是否启用试用期评估事项")
    private Integer assessEnabled;

    @Schema(description = "评估模板版本行id")
    private Long templateId;

    @Schema(description = "评估模板名称")
    private String templateName;

    @Schema(description = "AI 评价开关")
    private Integer aiEvalEnabled;

    @Schema(description = "被员工引用数")
    private Integer refCount;

    @Schema(description = "适用人群条件")
    private List<SchemeScopeVO> scopes;

    @Schema(description = "节点时间")
    private List<SchemeNodeTimeVO> nodeTimes;

    @Schema(description = "转正标准")
    private List<SchemeStandardVO> standards;

    @Schema(description = "流程传值映射")
    private List<SchemeValueMapVO> valueMaps;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    private Date updateTime;
}
