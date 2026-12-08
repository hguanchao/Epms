package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 事项状态（事项级）
 *
 * <p>本期只有「试用期评估」事项会被启用（需求 4.3.4），另两类事项创建后保持
 * 「未开始」且不可操作，保留状态字段是为了后续版本放开时不必改表。
 */
@Getter
@AllArgsConstructor
public enum ItemStatusEnum implements CodeEnum<Integer> {

    NOT_STARTED(1, "未开始"),

    IN_PROGRESS(2, "进行中"),

    COMPLETED(3, "已完成"),

    TERMINATED(4, "已终止");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 状态取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static ItemStatusEnum of(Integer code) {
        return EnumUtil.of(ItemStatusEnum.class, code);
    }
}
