package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 管培生类型
 */
@Getter
@AllArgsConstructor
public enum TraineeTypeEnum implements CodeEnum<Integer> {

    /**
     * 一类管培生
     */
    FIRST(1, "一类管培生"),

    /**
     * 二类管培生
     */
    SECOND(2, "二类管培生"),

    /**
     * 三类管培生
     */
    THIRD(3, "三类管培生");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static TraineeTypeEnum of(Integer code) {
        return EnumUtil.of(TraineeTypeEnum.class, code);
    }

    /**
     * 按中文名称前缀查找枚举
     *
     * <p>员工档案里的取值可能是「一类」，枚举描述是「一类管培生」；用前缀匹配兼容两种写法，
     * 但要求从第一个字开始一致，避免「二类」误命中其他类型。
     *
     * @param desc 中文名称或其前缀
     * @return 对应枚举；未匹配返回 null
     */
    public static TraineeTypeEnum ofDescPrefix(String desc) {
        if (desc == null || desc.isBlank()) {
            return null;
        }
        String prefix = desc.trim();
        return Arrays.stream(values())
                .filter(item -> item.getDesc().startsWith(prefix))
                .findFirst()
                .orElse(null);
    }
}
