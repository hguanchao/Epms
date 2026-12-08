package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * AI 总结状态
 *
 * <p>总结的任何失败分支都不影响转正发起：状态落到「总结失败」并用规则兜底文案，
 * 不改 {@code flow_status}、不回滚已写数据【设计 4.9.1】。
 */
@Getter
@AllArgsConstructor
public enum AiSummaryStatusEnum implements CodeEnum<Integer> {

    NOT_SUMMARIZED(1, "未总结"),

    SUMMARIZING(2, "总结中"),

    SUMMARIZED(3, "已总结"),

    FAILED(4, "总结失败"),

    NOT_REQUIRED(5, "不涉及");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 取值
     * @return 对应枚举；取值未定义时返回 null
     */
    public static AiSummaryStatusEnum of(Integer code) {
        return EnumUtil.of(AiSummaryStatusEnum.class, code);
    }
}
