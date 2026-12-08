package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import com.epm.common.core.utils.ObjUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 行政人员类别
 */
@Getter
@AllArgsConstructor
public enum AdminTypeEnum implements CodeEnum<Integer> {

    /**
     * 行政人员
     */
    ADMIN(1, "行政人员"),

    /**
     * 非行政人员
     */
    NON_ADMIN(2, "非行政人员");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static AdminTypeEnum of(Integer code) {
        return EnumUtil.of(AdminTypeEnum.class, code);
    }

    /**
     * 按中文名称查找枚举
     *
     * <p>员工档案里存的是推送原值（「非行政人员」），方案条件里存的是码值，
     * 匹配时先在这里归一化。
     *
     * @param desc 中文名称
     * @return 对应枚举；名称未定义时返回 null
     */
    public static AdminTypeEnum ofDesc(String desc) {
        return Arrays.stream(values())
                .filter(item -> ObjUtil.equals(item.getDesc(), desc))
                .findFirst()
                .orElse(null);
    }
}
