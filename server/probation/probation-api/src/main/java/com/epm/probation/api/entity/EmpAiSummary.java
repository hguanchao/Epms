package com.epm.probation.api.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.epm.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 总结结果
 *
 * <p>每个员工一行（uk_data），重算覆盖写。状态与失败原因与员工主档同步，
 * 主档便于列表筛选、本表留全文与调用成本。
 */
@Data
@TableName("ep_emp_ai_summary")
@EqualsAndHashCode(callSuper = true)
public class EmpAiSummary extends BaseEntity {

    @TableId
    private Long id;

    /**
     * 数据ID
     */
    private String dataId;

    /**
     * 总结状态 1未总结 2总结中 3已总结 4总结失败 5不涉及
     */
    private Integer summaryStatus;

    /**
     * 失败原因 1传输异常 2超时 3不可用 4内容非法
     */
    private Integer failReason;

    /**
     * AI 评价全文，模型生成或规则兜底
     */
    private String content;

    /**
     * 内容来源 1模型生成 2规则兜底
     */
    private Integer contentSource;

    /**
     * 模型标识
     */
    private String modelCode;

    /**
     * Prompt 模板版本
     */
    private String promptVersion;

    /**
     * 输入 token
     */
    private Integer promptTokens;

    /**
     * 输出 token
     */
    private Integer completionTokens;

    /**
     * 调用耗时 ms
     */
    private Integer costMs;
}
