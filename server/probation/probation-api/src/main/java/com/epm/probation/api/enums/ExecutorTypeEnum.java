package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 环节执行人类型
 *
 * <p>本期仅支持单一执行人【需求 4.2】，指定人员需要同时给出 {@code executorId}。
 */
@Getter
@AllArgsConstructor
public enum ExecutorTypeEnum implements CodeEnum<Integer> {

    /**
     * 被评估人：通常是结果确认环节，员工自己确认
     */
    EMPLOYEE(1, "被评估人"),

    /**
     * 领航员：方案匹配时确定
     */
    NAVIGATOR(2, "领航员"),

    /**
     * 直属上级：取员工主档的上级，推送时同步
     */
    DIRECT_LEADER(3, "直属上级"),

    /**
     * HRBP：按组织范围确定
     */
    HRBP(4, "HRBP"),

    /**
     * 指定人员：创建模板时指定固定人员
     */
    SPECIFIED(5, "指定人员");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 类型取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static ExecutorTypeEnum of(Integer code) {
        return EnumUtil.of(ExecutorTypeEnum.class, code);
    }
}
