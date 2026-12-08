package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 适用人群条件类型
 *
 * <p>不同条件之间「且」、同一条件内「或」、留空不限制【需求 4.3.2】。
 * 部门必填，其余可空。
 */
@Getter
@AllArgsConstructor
public enum ScopeTypeEnum implements CodeEnum<Integer> {

    /**
     * 部门：必填，存部门id
     */
    DEPT(1, "部门"),

    /**
     * 剔除部门：在部门范围内剔除指定部门及其下级，存部门id
     */
    EXCLUDE_DEPT(2, "剔除部门"),

    /**
     * 部门类别：存 {@link DeptCategoryEnum} 码值
     */
    DEPT_CATEGORY(3, "部门类别"),

    /**
     * 岗位：存标准岗位id
     */
    POST(4, "岗位"),

    /**
     * 职等：存 1~14，对应 L1~L14
     */
    JOB_LEVEL(5, "职等"),

    /**
     * 行政人员类别：存 {@link AdminTypeEnum} 码值
     */
    ADMIN_TYPE(6, "行政人员类别"),

    /**
     * 管培生类型：存 {@link TraineeTypeEnum} 码值
     */
    TRAINEE_TYPE(7, "管培生类型");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static ScopeTypeEnum of(Integer code) {
        return EnumUtil.of(ScopeTypeEnum.class, code);
    }
}
