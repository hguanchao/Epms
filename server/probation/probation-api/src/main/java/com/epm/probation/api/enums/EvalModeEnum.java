package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 评估方式
 *
 * <p>需求 4.1 定义为「定性 / 定量 / OKR」，但后台**锁定定量**：
 * 本期只支持按考核数据自动计分，不接受人工主观评分。
 * 保留其余取值是为了将来放开时不用改表结构和枚举。
 */
@Getter
@AllArgsConstructor
public enum EvalModeEnum implements CodeEnum<String> {

    QUALITATIVE("QUAL", "定性"),

    QUANTITATIVE("QUANT", "定量"),

    OKR("OKR", "OKR");

    /**
     * 本期唯一允许的评估方式
     */
    public static final EvalModeEnum LOCKED = QUANTITATIVE;

    @EnumValue
    private final String code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 方式取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static EvalModeEnum of(String code) {
        return EnumUtil.of(EvalModeEnum.class, code);
    }
}
