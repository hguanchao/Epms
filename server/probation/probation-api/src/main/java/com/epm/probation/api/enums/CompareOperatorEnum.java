package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 条件比较符
 *
 * <p>数值类与文本类分开：数值用符号（＞ ≥ …），文本用中文（等于 / 不等于）。
 * 考核数据的类型由 {@code ep_metric_dict.data_type} 决定，服务端必须校验
 * 传入的比较符与数据类型匹配——把「≥」用在文本字段上，汇算时永远算不出结果，
 * 而且不会报错，只会静默得 0 分。
 */
@Getter
@AllArgsConstructor
public enum CompareOperatorEnum implements CodeEnum<String> {

    GT("GT", "＞", "大于", true),

    GE("GE", "≥", "大于等于", true),

    LT("LT", "＜", "小于", true),

    LE("LE", "≤", "小于等于", true),

    EQ("EQ", "＝", "等于", true),

    NE("NE", "≠", "不等于", true),

    TEXT_EQ("TEXT_EQ", "等于", "等于", false),

    TEXT_NE("TEXT_NE", "不等于", "不等于", false);

    @EnumValue
    private final String code;

    /**
     * 页面与评分标准文案使用的符号
     */
    private final String symbol;

    private final String desc;

    /**
     * 是否用于数值型考核数据
     */
    private final boolean numeric;

    /**
     * 按取值查找枚举
     *
     * @param code 比较符取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static CompareOperatorEnum of(String code) {
        return EnumUtil.of(CompareOperatorEnum.class, code);
    }
}
