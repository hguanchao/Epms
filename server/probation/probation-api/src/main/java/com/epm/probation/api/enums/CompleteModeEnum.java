package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 环节完成方式
 *
 * <p>区分「人工确认」与「00:00 自动确认」是为了让流程记录只记人工动作（4.3.4），
 * 同时事后能判断某个环节到底是被谁结束的。
 */
@Getter
@AllArgsConstructor
public enum CompleteModeEnum implements CodeEnum<Integer> {

    MANUAL(1, "人工"),

    AUTO(2, "自动");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 完成方式取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static CompleteModeEnum of(Integer code) {
        return EnumUtil.of(CompleteModeEnum.class, code);
    }
}
