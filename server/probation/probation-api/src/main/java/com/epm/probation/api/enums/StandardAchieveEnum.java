package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 转正标准达成状态
 */
@Getter
@AllArgsConstructor
public enum StandardAchieveEnum implements CodeEnum<Integer> {

    PENDING(1, "待判定"),

    ACHIEVED(2, "已达成"),

    NOT_ACHIEVED(3, "未达成");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static StandardAchieveEnum of(Integer code) {
        return EnumUtil.of(StandardAchieveEnum.class, code);
    }
}
