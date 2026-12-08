package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 领航员类型
 *
 * <p>同一个字段在两种分配方式下语义不同【需求 4.3.3】：
 * <ul>
 *   <li>自动匹配：谁**担任**领航员——直属上级或指定人员；</li>
 *   <li>人工分配：谁**负责分配**——HRBP 或直属上级，指定人员本期置灰禁用。</li>
 * </ul>
 * 所以合法组合是「自动 + 1/2」「人工 + 1/3」，校验见 {@code SchemeRuleChecker}。
 */
@Getter
@AllArgsConstructor
public enum NavigatorTypeEnum implements CodeEnum<Integer> {

    /**
     * 直属上级
     */
    DIRECT_LEADER(1, "直属上级"),

    /**
     * 指定人员：自动匹配时需同时给出人员 id；人工分配本期禁用
     */
    SPECIFIED(2, "指定人员"),

    /**
     * HRBP：仅人工分配可用
     */
    HRBP(3, "HRBP");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static NavigatorTypeEnum of(Integer code) {
        return EnumUtil.of(NavigatorTypeEnum.class, code);
    }
}
