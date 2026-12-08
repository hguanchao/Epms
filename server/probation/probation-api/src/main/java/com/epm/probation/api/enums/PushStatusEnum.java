package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 任职推送处理状态
 *
 * <p>与 {@code ep_push_log.status} 一一对应。成功与忽略必须分开：忽略是「按规则不该建档」
 * 的正常结果（未命中条件 A/B、离职但无在册记录），不是失败，混在一起会让失败率指标失真。
 */
@Getter
@AllArgsConstructor
public enum PushStatusEnum implements CodeEnum<Integer> {

    /**
     * 待处理
     */
    PENDING(1, "待处理"),

    /**
     * 处理成功
     */
    SUCCESS(2, "成功"),

    /**
     * 处理失败，可重试
     */
    FAILED(3, "失败"),

    /**
     * 按规则忽略，不是异常
     */
    IGNORED(4, "忽略");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static PushStatusEnum of(Integer code) {
        return EnumUtil.of(PushStatusEnum.class, code);
    }
}
