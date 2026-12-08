package com.epm.probation.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 试用中 tab 的 6 个指标卡【需求 6.1、设计 5.5.1】
 *
 * <p>与当前筛选条件无关、与分页解耦：一条聚合 SQL 全量统计可见范围内员工，
 * 缓存 60s；任务执行期间不使用缓存，避免看到中间态。
 */
@Data
public class ProbationSummaryVO {

    @Schema(description = "待转正：试用中全量")
    private long pendingRegular;

    @Schema(description = "即将到期：0 ≤ 距离预计转正 ≤ 30 天")
    private long expiringSoon;

    @Schema(description = "到期未发起申请：已过期且流程状态四类")
    private long overdueNotLaunched;

    @Schema(description = "到期未转正：已过期，不看流程状态")
    private long overdueNotRegular;

    @Schema(description = "AI 评估未通过")
    private long aiFailed;

    @Schema(description = "方案异常：评估状态=方案匹配异常")
    private long schemeError;
}
