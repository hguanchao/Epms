package com.epm.probation.biz.service;

/**
 * AI 总结服务
 *
 * <p>任何异常分支都不抛异常、不改 {@code flow_status}、不回滚已写数据、不自动重试，
 * 且对用户无提示【需求 5.4(4)】。返回值只用于日志与联调排查。
 */
public interface IAiSummaryService {

    /**
     * 生成总结
     *
     * <p>关闭 AI 评价配置时写「不涉及」；开启时组装四部分数据、调用模型、校验内容，
     * 任一失败走规则兜底并写失败原因。重复调用覆盖写同一行。
     *
     * @param dataId 数据ID
     * @return 总结全文；员工或方案不存在时返回 null
     */
    String summarize(String dataId);
}
