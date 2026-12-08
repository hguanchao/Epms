package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 试用期状态（员工级）
 *
 * <p>取值与需求 7.1 一一对应，落库为 code，接口按枚举名输出。
 *
 * <p>该状态只能由两个入口驱动：M01 任职推送（新增/更新）、M09 转正回传（终态）。
 * 业务代码禁止直接赋值，否则「已通过优先于未通过」的判定顺序会被绕过。
 */
@Getter
@AllArgsConstructor
public enum ProbationStatusEnum implements CodeEnum<Integer> {

    PROBATION(1, "试用中"),

    PASSED(2, "已通过"),

    FAILED(3, "未通过");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 状态取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static ProbationStatusEnum of(Integer code) {
        return EnumUtil.of(ProbationStatusEnum.class, code);
    }
}
