package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 计分方式
 *
 * <p>需求 4.1 定义为「自动计算 / 人工评分」，但后台**锁定自动计算**：
 * 得分只能由考核数据按规则命中得出，避免同一指标出现无法解释的手工分。
 */
@Getter
@AllArgsConstructor
public enum ScoreModeEnum implements CodeEnum<String> {

    AUTO("AUTO", "自动计算"),

    MANUAL("MANUAL", "人工评分");

    /**
     * 本期唯一允许的计分方式
     */
    public static final ScoreModeEnum LOCKED = AUTO;

    @EnumValue
    private final String code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 方式取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static ScoreModeEnum of(String code) {
        return EnumUtil.of(ScoreModeEnum.class, code);
    }
}
