package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 推送类型
 *
 * <p>与 {@code ep_push_log.push_type} 对应，仅用于日志分类：受理时按「该员工是否已有试用中记录」
 * 预判，命中更新、未命中新增。真实结论以处理结果为准。
 */
@Getter
@AllArgsConstructor
public enum PushTypeEnum implements CodeEnum<Integer> {

    /**
     * 新增
     */
    CREATE(1, "新增"),

    /**
     * 更新
     */
    UPDATE(2, "更新");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static PushTypeEnum of(Integer code) {
        return EnumUtil.of(PushTypeEnum.class, code);
    }
}
