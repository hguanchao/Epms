package com.epm.probation.api.enums;

import com.epm.common.core.utils.ObjUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 用工类型
 *
 * <p>只有「合同工」「实习人员」参与试用期判定，其余取值（如劳务派遣）不纳入。
 * 与岗位状态一样按中文原值匹配。
 */
@Getter
@AllArgsConstructor
public enum EmploymentTypeEnum {

    /**
     * 合同工
     */
    CONTRACT("合同工"),

    /**
     * 实习人员
     */
    INTERN("实习人员");

    private final String desc;

    /**
     * 按中文取值查找枚举
     *
     * @param desc 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static EmploymentTypeEnum of(String desc) {
        return Arrays.stream(values())
                .filter(item -> ObjUtil.equals(item.getDesc(), desc))
                .findFirst()
                .orElse(null);
    }

    /**
     * 是否合同工
     *
     * @param desc 用工类型
     * @return 是否合同工
     */
    public static boolean isContract(String desc) {
        return ObjUtil.equals(CONTRACT.desc, desc);
    }

    /**
     * 是否实习人员
     *
     * @param desc 用工类型
     * @return 是否实习人员
     */
    public static boolean isIntern(String desc) {
        return ObjUtil.equals(INTERN.desc, desc);
    }
}
