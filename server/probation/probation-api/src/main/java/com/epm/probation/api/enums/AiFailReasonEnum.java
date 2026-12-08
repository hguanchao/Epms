package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * AI 总结失败原因
 *
 * <p>枚举值落在 {@code ep_employee.ai_fail_reason}，仅在总结失败时有值；
 * 关闭 AI 评价配置时状态为「不涉及」，失败原因为空。
 */
@Getter
@AllArgsConstructor
public enum AiFailReasonEnum implements CodeEnum<Integer> {

    DATA_TRANSFER(1, "传输异常"),

    MODEL_TIMEOUT(2, "模型超时"),

    MODEL_UNAVAILABLE(3, "模型不可用"),

    INVALID_CONTENT(4, "内容非法");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static AiFailReasonEnum of(Integer code) {
        return EnumUtil.of(AiFailReasonEnum.class, code);
    }
}
