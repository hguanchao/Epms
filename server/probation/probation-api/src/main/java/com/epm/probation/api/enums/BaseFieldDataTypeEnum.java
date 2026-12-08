package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 基座转正表单字段的数据类型
 *
 * <p>与 {@code ep_base_field.data_type} 一一对应。取值随基座推送报文落库，
 * 但报文里传的是数字码而非枚举名——对接方不必知道本系统的枚举命名。
 */
@Getter
@AllArgsConstructor
public enum BaseFieldDataTypeEnum implements CodeEnum<Integer> {

    /**
     * 数值
     */
    NUMBER(1, "数值"),

    /**
     * 文本
     */
    TEXT(2, "文本"),

    /**
     * 日期
     */
    DATE(3, "日期");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static BaseFieldDataTypeEnum of(Integer code) {
        return EnumUtil.of(BaseFieldDataTypeEnum.class, code);
    }
}
