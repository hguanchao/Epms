package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * AI 建议与实际转正结论的一致性（派生字段，不落库）【设计 4.9.4】
 */
@Getter
@AllArgsConstructor
public enum ConsistencyEnum implements CodeEnum<Integer> {

    CONSISTENT(1, "一致"),

    INCONSISTENT(2, "不一致"),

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
    public static ConsistencyEnum of(Integer code) {
        return EnumUtil.of(ConsistencyEnum.class, code);
    }
}
