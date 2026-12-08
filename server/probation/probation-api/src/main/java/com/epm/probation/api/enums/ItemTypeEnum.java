package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 事项类型
 *
 * <p>本期只有「试用期评估」会生成，另两类保留取值用于展示历史兼容数据【需求 4.3.4】。
 */
@Getter
@AllArgsConstructor
public enum ItemTypeEnum implements CodeEnum<Integer> {

    MENTOR_PLAN(1, "带教计划制定"),

    ASSESSMENT(2, "试用期评估"),

    STORE_STUDY(3, "门店学习");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 类型取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static ItemTypeEnum of(Integer code) {
        return EnumUtil.of(ItemTypeEnum.class, code);
    }
}
