package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 环节类型
 *
 * <p>本期只开放两个可见环节：目标确认、结果确认【需求 3.5、D-04】。
 * 「目标制定」「终评」「归档」都不是可见环节，不在此枚举内。
 */
@Getter
@AllArgsConstructor
public enum NodeTypeEnum implements CodeEnum<Integer> {

    /**
     * 目标确认：入职后按方案配置的偏移量开启
     */
    TARGET_CONFIRM(1, "目标确认"),

    /**
     * 结果确认：预计转正日前按方案配置的偏移量开启，前置为目标确认完成且内部记账完成
     */
    RESULT_CONFIRM(2, "结果确认");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 状态取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static NodeTypeEnum of(Integer code) {
        return EnumUtil.of(NodeTypeEnum.class, code);
    }
}
