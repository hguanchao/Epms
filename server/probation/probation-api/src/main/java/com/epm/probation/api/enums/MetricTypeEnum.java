package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 指标类型
 *
 * <p>本期固定三类，不随配置变化【需求 4.1】。类型决定汇算时的正负向：
 * 加分项只加不减、减分项只减不加，评估项按规则得分。
 */
@Getter
@AllArgsConstructor
public enum MetricTypeEnum implements CodeEnum<Integer> {

    /**
     * 评估项：按规则正负向计分
     */
    EVALUATION(1, "评估项"),

    /**
     * 加分项：得分向上累加
     */
    BONUS(2, "加分项"),

    /**
     * 减分项：得分向下扣减
     */
    DEDUCTION(3, "减分项");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 类型取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static MetricTypeEnum of(Integer code) {
        return EnumUtil.of(MetricTypeEnum.class, code);
    }
}
