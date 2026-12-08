package com.epm.probation.api.dto;

import lombok.Data;

/**
 * 到期环节候选行
 *
 * <p>只带跑批需要的四列：主键用于更新，{@code dataId} 用于日志与分片排查，
 * {@code itemId} / {@code nodeType} 用于判断是否需要置内部记账位。
 * 不查整行是因为任务按天全量扫描，宽表（{@code ep_emp_node} 有 18 列）
 * 会把无用的执行人、审计字段一并拉进内存。
 */
@Data
public class NodeDueCandidate {

    /**
     * 环节主键
     */
    private Long id;

    /**
     * 数据ID
     */
    private String dataId;

    /**
     * 事项ID
     */
    private Long itemId;

    /**
     * 环节类型 1目标确认 2结果确认
     */
    private Integer nodeType;
}
