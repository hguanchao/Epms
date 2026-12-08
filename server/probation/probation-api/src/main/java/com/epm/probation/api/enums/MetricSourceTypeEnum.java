package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 关键考核数据的引用来源（位标记，可组合）
 *
 * <p>同一个数据编码可能同时被指标计分、转正标准、流程传值引用，落库是逗号拼接的
 * 位集合（如 {@code 1,2}）。冻结判定看位，不能做字符串等值比较。
 */
@Getter
@AllArgsConstructor
public enum MetricSourceTypeEnum implements CodeEnum<Integer> {

    METRIC_CALC(1, "指标计算"),

    STANDARD(2, "转正标准"),

    VALUE_MAP(4, "流程传值");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 来源取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static MetricSourceTypeEnum of(Integer code) {
        return EnumUtil.of(MetricSourceTypeEnum.class, code);
    }
}
