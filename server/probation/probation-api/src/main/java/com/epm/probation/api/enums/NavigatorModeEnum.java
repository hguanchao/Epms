package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 领航员分配方式
 */
@Getter
@AllArgsConstructor
public enum NavigatorModeEnum implements CodeEnum<Integer> {

    /**
     * 自动匹配：匹配方案时直接算出领航员
     */
    AUTO(1, "自动匹配"),

    /**
     * 人工分配：由 HRBP 或直属上级在进度管理中指定
     */
    MANUAL(2, "人工分配");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static NavigatorModeEnum of(Integer code) {
        return EnumUtil.of(NavigatorModeEnum.class, code);
    }
}
