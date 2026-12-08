package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 汇算触发来源
 *
 * <p>写进 {@code ep_emp_assessment.calc_source}，用于回答「这次分数是怎么来的」：
 * 结果确认产生的分数与发起前强制重算的分数可能不同（中间有数据调整），必须留痕。
 */
@Getter
@AllArgsConstructor
public enum CalcSourceEnum implements CodeEnum<Integer> {

    NODE_COMPLETE(1, "环节完成"),

    SCHEDULED(2, "定时补算"),

    BEFORE_LAUNCH(3, "发起前重算");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 来源取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static CalcSourceEnum of(Integer code) {
        return EnumUtil.of(CalcSourceEnum.class, code);
    }
}
