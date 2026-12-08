package com.epm.probation.biz.domain;

import com.epm.common.core.utils.StrUtil;
import com.epm.probation.api.enums.MetricSourceTypeEnum;

import java.math.BigDecimal;

/**
 * 考核数据冻结判定
 *
 * <p>冻结粒度是「数据类别」不是「员工」【D-21】：出分后只有被指标计分引用的数据
 * 才冻结；仅被转正标准或流程传值引用的数据仍每日更新。延期转正清空得分后自动解冻，
 * 因此这里只读当前分数，不在数据行上打冻结标记。
 */
public final class MetricFreezePolicy {

    private MetricFreezePolicy() {
    }

    /**
     * 是否冻结
     *
     * @param finalScore  员工最终得分
     * @param sourceTypes 来源位集合，如 {@code 1,2}
     * @return true 表示本次更新应跳过该项
     */
    public static boolean isFrozen(BigDecimal finalScore, String sourceTypes) {
        if (finalScore == null || StrUtil.isBlank(sourceTypes)) {
            return false;
        }
        String metricCode = StrUtil.toStr(MetricSourceTypeEnum.METRIC_CALC.getCode());
        for (String item : sourceTypes.split(",")) {
            if (metricCode.equals(item.trim())) {
                return true;
            }
        }
        return false;
    }
}
