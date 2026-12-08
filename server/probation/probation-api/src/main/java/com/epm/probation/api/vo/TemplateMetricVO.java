package com.epm.probation.api.vo;

import com.epm.probation.api.enums.MetricTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 模板中的指标项
 *
 * <p>展示所需的名称、计分上限、评分标准全部来自指标当前版与本模板引用的指标版本行，
 * 模板自身不冗余这些字段——冗余后改指标名称，模板里会长期显示旧名。
 */
@Data
public class TemplateMetricVO {

    @Schema(description = "指标版本行id（模板引用的就是它）")
    private Long metricId;

    @Schema(description = "指标稳定标识")
    private String metricConfigKey;

    @Schema(description = "指标版本号，员工固化时写入 ep_emp_config_ref")
    private Integer metricVersion;

    @Schema(description = "指标所属分类id")
    private Long categoryId;

    @Schema(description = "指标所属分类名称")
    private String categoryName;

    @Schema(description = "指标名称")
    private String metricName;

    @Schema(description = "指标说明")
    private String metricDesc;

    @Schema(description = "指标类型：EVALUATION BONUS DEDUCTION")
    private MetricTypeEnum metricType;

    @Schema(description = "指标类型名称")
    private String metricTypeName;

    @Schema(description = "评估方式名称，本期恒为「定量」")
    private String evalModeName;

    @Schema(description = "计分方式名称，本期恒为「自动计算」")
    private String scoreModeName;

    @Schema(description = "评分标准文案，多条规则按行拼接")
    private String standardText;

    @Schema(description = "计分规则明细")
    private List<MetricRuleVO> rules;

    @Schema(description = "计分上限")
    private Integer scoreCap;

    @Schema(description = "关联考核数据，格式「数据名称：获取方式」，每项一条")
    private List<String> metricRefs;

    @Schema(description = "权重%，仅评估项有值")
    private BigDecimal weight;

    @Schema(description = "排序")
    private Integer sortNo;
}
