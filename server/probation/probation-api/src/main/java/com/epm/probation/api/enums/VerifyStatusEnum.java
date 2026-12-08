package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 考核数据校验状态（员工级）
 *
 * <p>指标类与标准类两次校验合并成这一个字段：都通过才正常，任一不通过即异常。
 * 具体是哪一类不通过写在 {@code verify_detail} 里，用于生成阻断文案。
 */
@Getter
@AllArgsConstructor
public enum VerifyStatusEnum implements CodeEnum<Integer> {

    PENDING(1, "待验证"),

    NORMAL(2, "正常"),

    ABNORMAL(3, "异常");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 状态取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static VerifyStatusEnum of(Integer code) {
        return EnumUtil.of(VerifyStatusEnum.class, code);
    }
}
