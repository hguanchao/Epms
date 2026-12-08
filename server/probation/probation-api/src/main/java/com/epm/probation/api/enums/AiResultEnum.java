package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * AI 评估结果
 *
 * <p>与转正后的 {@code probation_status} 一致性是派生字段，不落库【设计 4.9.4】。
 * 结果计算不依赖 AI 评价配置开关：开关只控制「总结」是否调用模型【L-16】。
 */
@Getter
@AllArgsConstructor
public enum AiResultEnum implements CodeEnum<Integer> {

    PASSED(1, "通过"),

    FAILED(2, "不通过"),

    NOT_REQUIRED(3, "不涉及"),

    UN_EVALUATED(4, "未评估");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static AiResultEnum of(Integer code) {
        return EnumUtil.of(AiResultEnum.class, code);
    }
}
