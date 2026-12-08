package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import com.epm.common.core.utils.ObjUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 部门类别
 *
 * <p>13 项，顺序按需求 4.3.2 的枚举顺序固定，不随组织调整变化。
 * 早期分册写「14 项」为笔误，L-05 已确认。
 *
 * <p>数据来源：基座不提供类别字段，由组织同步任务按父部门路径规则推导后物化到
 * {@code ep_org.dept_category}（设计 4.2.1）。
 */
@Getter
@AllArgsConstructor
public enum DeptCategoryEnum implements CodeEnum<Integer> {

    FUNCTION_CENTER(1, "职能中心"),
    REGION(2, "大区"),
    PROVINCE(3, "省区"),
    OPERATION_AREA_L1(4, "一级营运区"),
    OPERATION_AREA_L2(5, "二级营运区"),
    REGION_OFFICE(6, "大区办"),
    PROVINCE_OFFICE(7, "省区办"),
    OPERATION_OFFICE(8, "营运区办"),
    DISTRICT(9, "片区"),
    STORE(10, "门店"),
    PHARMA_FACTORY(11, "药厂"),
    WAREHOUSE(12, "仓库"),
    MOBILE_GROUP(13, "机动小组");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static DeptCategoryEnum of(Integer code) {
        return EnumUtil.of(DeptCategoryEnum.class, code);
    }

    /**
     * 按中文名称查找枚举
     *
     * <p>基座推送报文里带的是中文（{@code "deptCategory": "门店"}），
     * 试用期判定按名称比对，避免调用方每次自己拼 {@code getDesc()}。
     *
     * @param desc 中文名称
     * @return 对应枚举；名称未定义时返回 null
     */
    public static DeptCategoryEnum ofDesc(String desc) {
        return Arrays.stream(values())
                .filter(item -> ObjUtil.equals(item.getDesc(), desc))
                .findFirst()
                .orElse(null);
    }
}
