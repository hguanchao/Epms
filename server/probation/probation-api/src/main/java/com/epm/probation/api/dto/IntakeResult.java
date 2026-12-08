package com.epm.probation.api.dto;

import com.epm.probation.api.enums.ProbationStatusEnum;
import lombok.Data;

/**
 * 任职推送的处理结果
 *
 * <p>{@code ignored} 是正常结论而不是错误：未命中条件 A/B、或离职但无在册记录时，
 * 按需求 3.3 就该「不新增、直接结束」。调用方据此把日志记为忽略，不计入失败率。
 */
@Data
public class IntakeResult {

    /**
     * 数据ID，忽略时为空
     */
    private String dataId;

    /**
     * 是否本次新建
     */
    private boolean created;

    /**
     * 是否按规则忽略
     */
    private boolean ignored;

    /**
     * 忽略原因，仅 ignored 时有值
     */
    private String ignoreReason;

    /**
     * 处理后的试用期状态
     */
    private ProbationStatusEnum probationStatus;

    /**
     * 构造忽略结果
     *
     * @param reason 忽略原因
     * @return 忽略结果
     */
    public static IntakeResult ignored(String reason) {
        IntakeResult result = new IntakeResult();
        result.setIgnored(true);
        result.setIgnoreReason(reason);
        return result;
    }
}
