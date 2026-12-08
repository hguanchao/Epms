package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 得分规则内多个条件的满足方式
 *
 * <p>「全部」对应且、要求条件同时成立；「任一」对应或、命中一个即得分。
 * 一个规则要么全满足要么全不满足，不存在部分满足按比例折算。
 */
@Getter
@AllArgsConstructor
public enum SatisfyModeEnum implements CodeEnum<Integer> {

    ALL(1, "全部", "且"),

    ANY(2, "任一", "或");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 生成评分标准文案时使用的连接词
     */
    private final String joiner;

    /**
     * 按取值查找枚举
     *
     * @param code 满足方式取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static SatisfyModeEnum of(Integer code) {
        return EnumUtil.of(SatisfyModeEnum.class, code);
    }
}
