package com.epm.probation.api.vo;

import com.epm.probation.api.enums.ConsistencyEnum;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 员工详情抽屉（管理端只读）【需求 6.3】
 *
 * <p>五个区域：标题 → 基本信息（9 项 + 展开 8 项）→ 试用期信息 →
 * 三个 tab（转正标准 / 试用期评估 / AI 评价）。AI 一致性只在非试用中 tab 进入时展示，
 * 由 Controller 传 {@code showConsistency} 控制，服务端不自行猜测调用来源。
 */
@Data
public class EmployeeDetailVO {

    private String dataId;
    private String empId;
    private String empName;

    /**
     * 基本信息：默认展示 9 项，其余由前端展开
     */
    private Map<String, String> basicInfo;

    /**
     * 试用期信息
     */
    private ProbationInfo probationInfo;

    /**
     * 转正标准 tab：标准文案 + 达成状态
     */
    private List<StandardRowVO> standards;

    /**
     * 试用期评估 tab：复用员工端评估详情（8 列 + 流程记录）
     */
    private AssessmentVO assessment;

    /**
     * AI 评价 tab：全文，保留换行；无总结时为 null
     */
    private String aiSummary;

    @Data
    public static class ProbationInfo {
        private String schemeName;
        private String schemeTypeName;
        private String probationStatusName;
        private String assessmentStatusName;
        private String flowStatusName;
        private String verifyStatusName;
        private String aiResultName;
        private String finalScore;
        private String expectedRegularDate;
        private String applyDate;
        private ConsistencyEnum consistency;
    }

    @Data
    public static class StandardRowVO {
        private Integer seqNo;
        private String standardText;
        private String achieveStatus;
    }
}
