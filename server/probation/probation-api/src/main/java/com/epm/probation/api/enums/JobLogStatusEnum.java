package com.epm.probation.api.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.epm.common.core.enums.CodeEnum;
import com.epm.common.core.utils.EnumUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 任务执行日志状态
 *
 * <p>对应 {@code ep_job_log.status}。批次汇总行用「成功 / 失败」，
 * 「跳过」留给「本来该处理但前置条件不满足」的场景，需在失败原因里写清原因。
 *
 * <p>单条成功不落库：1 万员工每天两条环节，成功也记会日均 2 万行，
 * 对排障没有增量信息，成功与否由批次汇总行回答。
 */
@Getter
@AllArgsConstructor
public enum JobLogStatusEnum implements CodeEnum<Integer> {

    /**
     * 成功：含部分成功（失败条数另行记在原因里）
     */
    SUCCESS(1, "成功"),

    /**
     * 失败：整批异常或单条处理异常
     */
    FAILED(2, "失败"),

    /**
     * 跳过：前置条件不满足，未执行
     */
    SKIPPED(3, "跳过");

    @EnumValue
    private final Integer code;

    private final String desc;

    /**
     * 按取值查找枚举
     *
     * @param code 状态取值
     * @return 对应枚举；取值未定义时返回 null，由调用方决定是否报错
     */
    public static JobLogStatusEnum of(Integer code) {
        return EnumUtil.of(JobLogStatusEnum.class, code);
    }
}
