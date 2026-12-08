package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 评估状态（员工级）
 *
 * <p>取值与需求 7.2 一一对应，终态为「不涉及 / 已完成」。
 * 「已终止」是环节状态而非评估状态，不要混用。
 */
@Getter
@AllArgsConstructor
public enum AssessmentStatusEnum implements CodeEnum<Integer> {

    MATCH_ERROR(1, "方案匹配异常"),

    NOT_REQUIRED(2, "不涉及"),

    IN_PROGRESS(3, "评估中"),

    COMPLETED(4, "已完成");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 状态取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static AssessmentStatusEnum of(Integer code) {
        return EnumUtil.of(AssessmentStatusEnum.class, code);
    }
}
