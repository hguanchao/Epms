package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 方案类型
 *
 * <p>类型决定「预计转正时间」与「申请时间」两组字段的取值方式【需求 4.3.1】：
 * 试用期转正固定取试用期结束时间，实习生按入职后 N 个月推算。
 */
@Getter
@AllArgsConstructor
public enum SchemeTypeEnum implements CodeEnum<Integer> {

    /**
     * 试用期转正：预计转正时间 = 同试用期结束时间
     */
    PROBATION(1, "试用期转正"),

    /**
     * 实习生通过考核期：预计转正时间 = 入职后 N 个月
     */
    INTERN(2, "实习生通过考核期");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 类型取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static SchemeTypeEnum of(Integer code) {
        return EnumUtil.of(SchemeTypeEnum.class, code);
    }
}
