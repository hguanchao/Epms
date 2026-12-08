package com.epm.probation.biz.domain;

import com.epm.common.core.constant.IntConst;
import com.epm.probation.api.dto.TemplateMetricDTO;
import com.epm.probation.api.dto.TemplateNodeDTO;
import com.epm.probation.api.entity.Metric;
import com.epm.probation.api.enums.ExecutorTypeEnum;
import com.epm.probation.api.enums.MetricTypeEnum;
import com.epm.probation.api.enums.NodeTypeEnum;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 模板保存期校验
 *
 * <p>把跨字段规则收在一处，服务层只负责「收集错误 → 一次抛出」：
 * 需求 4.13 要求一次性返回全部问题，逐条中断会让 HR 改一处提交一次。
 *
 * <p>纯函数、不依赖 Spring 与数据库，单元测试可直接构造 DTO 覆盖边界。
 */
public final class TemplateRuleChecker {

    /**
     * 常规区权重合计，必须精确等于 100
     */
    public static final BigDecimal FULL_WEIGHT = new BigDecimal("100");

    private TemplateRuleChecker() {
    }

    /**
     * 校验环节配置
     *
     * @param nodes 环节列表，允许为空（服务层会补默认环节）
     * @return 错误信息；为空表示通过
     */
    public static List<String> checkNodes(List<TemplateNodeDTO> nodes) {
        List<String> errors = new ArrayList<>();
        if (nodes == null || nodes.isEmpty()) {
            return errors;
        }
        Set<NodeTypeEnum> types = new HashSet<>(nodes.size());
        for (TemplateNodeDTO node : nodes) {
            if (!types.add(node.getNodeType())) {
                errors.add("环节[" + node.getNodeType().getDesc() + "]只能添加一次");
            }
            if (ExecutorTypeEnum.SPECIFIED == node.getExecutorType()
                    && (node.getExecutorId() == null || node.getExecutorId().isBlank())) {
                errors.add("环节[" + node.getNodeType().getDesc() + "]执行人选择指定人员时必须指定具体人员");
            }
        }
        return errors;
    }

    /**
     * 校验评估内容
     *
     * @param metrics      提交的指标项
     * @param metricMap    指标id到实体的映射，需包含历史版本行（模板可能仍引用旧版本）
     * @param keptMetricIds 当前版本已引用的指标id集合，用于区分「原有」与「新增」
     * @return 错误信息；为空表示通过
     */
    public static List<String> checkMetrics(List<TemplateMetricDTO> metrics,
                                            Map<Long, Metric> metricMap,
                                            Set<Long> keptMetricIds) {
        List<String> errors = new ArrayList<>();
        Set<Long> seen = new HashSet<>(metrics.size());
        BigDecimal weightTotal = BigDecimal.ZERO;

        for (TemplateMetricDTO item : metrics) {
            Long metricId = item.getMetricId();
            if (!seen.add(metricId)) {
                errors.add("指标[id=" + metricId + "]重复添加");
                continue;
            }
            Metric metric = metricMap.get(metricId);
            if (metric == null) {
                errors.add("指标[id=" + metricId + "]不存在或已删除");
                continue;
            }
            String name = metric.getMetricName();
            boolean kept = keptMetricIds.contains(metricId);
            // 已引用的指标即使后来停用也允许保留：需求 4.2「停用后模板无法引用，已引用不受影响」
            if (!kept && !IntConst.ONE.equals(metric.getStatus())) {
                errors.add("指标[" + name + "]已停用，不能新增引用");
            }
            if (!kept && !IntConst.ONE.equals(metric.getIsCurrent())) {
                errors.add("指标[" + name + "]已发布新版本，请重新选择");
            }

            MetricTypeEnum type = MetricTypeEnum.of(metric.getMetricType());
            if (MetricTypeEnum.EVALUATION == type) {
                BigDecimal weight = item.getWeight();
                if (weight == null) {
                    errors.add("指标[" + name + "]缺少权重");
                    continue;
                }
                if (weight.signum() <= 0) {
                    errors.add("指标[" + name + "]权重必须大于0");
                    continue;
                }
                if (weight.stripTrailingZeros().scale() > 0) {
                    errors.add("指标[" + name + "]权重必须是正整数");
                    continue;
                }
                if (weight.compareTo(FULL_WEIGHT) > 0) {
                    errors.add("指标[" + name + "]权重不能超过100");
                    continue;
                }
                weightTotal = weightTotal.add(weight);
            } else if (item.getWeight() != null && item.getWeight().signum() != 0) {
                // 加减分项不参与权重分配，传 0 视为未填，非 0 则是前端把评估项的权重错挂过来了
                errors.add("指标[" + name + "]为" + type.getDesc() + "，不能设置权重");
            }
        }

        // 权重和只在没有单条错误时才检查：单条缺失会让合计永远不等于 100，一起报会淹没真正的原因
        if (errors.isEmpty() && weightTotal.compareTo(FULL_WEIGHT) != 0) {
            errors.add("权重之和不等于100%，请重新设置（当前 "
                    + weightTotal.stripTrailingZeros().toPlainString() + "%）");
        }
        return errors;
    }
}
