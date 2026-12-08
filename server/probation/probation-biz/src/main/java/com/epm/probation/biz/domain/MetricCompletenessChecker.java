package com.epm.probation.biz.domain;

import com.epm.common.core.constant.IntConst;
import com.epm.common.core.utils.CollUtil;
import com.epm.probation.api.dto.VerifyOutcome;
import com.epm.probation.api.entity.EmpKeyMetric;
import com.epm.probation.api.entity.EmpMetricValue;
import com.epm.probation.api.enums.MetricSourceTypeEnum;
import com.epm.probation.api.enums.VerifyStatusEnum;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 考核数据完整性校验（纯函数）
 *
 * <p>指标类与标准类分别判定、合并成一个员工级状态【设计 4.5.2】。
 * 判定只看 {@code has_value}：剔除名单写入的「不考核」也是有效值，不算缺失。
 */
public final class MetricCompletenessChecker {

    private MetricCompletenessChecker() {
    }

    /**
     * 校验
     *
     * @param keyMetrics 员工关键考核数据集合
     * @param values     考核数据值，按编码索引
     * @param withMetric 是否校验指标类（方案未设评估事项时跳过）
     * @return 校验结果
     */
    public static VerifyOutcome check(Collection<EmpKeyMetric> keyMetrics,
                                      Map<String, EmpMetricValue> values, boolean withMetric) {
        List<String> missingMetric = new ArrayList<>();
        List<String> missingStandard = new ArrayList<>();
        if (CollUtil.isNotEmpty(keyMetrics)) {
            for (EmpKeyMetric keyMetric : keyMetrics) {
                EmpMetricValue value = values == null ? null : values.get(keyMetric.getMetricCode());
                boolean hasValue = value != null && IntConst.ONE.equals(value.getHasValue());
                if (hasValue) {
                    continue;
                }
                if (withMetric && hasSource(keyMetric, MetricSourceTypeEnum.METRIC_CALC)) {
                    missingMetric.add(keyMetric.getMetricCode());
                }
                if (hasSource(keyMetric, MetricSourceTypeEnum.STANDARD)) {
                    missingStandard.add(keyMetric.getMetricCode());
                }
            }
        }
        VerifyStatusEnum metricStatus = withMetric
                ? statusOf(missingMetric) : null;
        VerifyStatusEnum standardStatus = statusOf(missingStandard);
        boolean normal = (metricStatus == null || metricStatus == VerifyStatusEnum.NORMAL)
                && standardStatus == VerifyStatusEnum.NORMAL;
        return new VerifyOutcome(metricStatus, standardStatus,
                normal ? VerifyStatusEnum.NORMAL : VerifyStatusEnum.ABNORMAL,
                List.copyOf(missingMetric), List.copyOf(missingStandard));
    }

    /**
     * 来源位是否包含指定类型
     *
     * @param keyMetric 关键数据引用
     * @param type      来源类型
     * @return 是否包含
     */
    private static boolean hasSource(EmpKeyMetric keyMetric, MetricSourceTypeEnum type) {
        String sourceTypes = keyMetric.getSourceTypes();
        if (sourceTypes == null) {
            return false;
        }
        String code = String.valueOf(type.getCode());
        for (String item : sourceTypes.split(",")) {
            if (code.equals(item.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 缺失列表对应的状态
     *
     * @param missing 缺失编码
     * @return 无缺失为正常，否则异常
     */
    private static VerifyStatusEnum statusOf(List<String> missing) {
        return missing.isEmpty() ? VerifyStatusEnum.NORMAL : VerifyStatusEnum.ABNORMAL;
    }
}
