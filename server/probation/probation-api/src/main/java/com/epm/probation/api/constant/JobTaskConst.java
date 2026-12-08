package com.epm.probation.api.constant;

/**
 * 跑批任务常量
 *
 * <p>任务编码同时用于三处，必须保持一致：{@code @XxlJob} 的 handler 名、
 * 调度中心的 JobHandler 配置、{@code ep_job_log.task_code}。改名等于换任务，
 * 调度中心需同步改配置，否则任务静默不执行。
 */
public final class JobTaskConst {

    /**
     * 00:00 环节超期自动确认
     */
    public static final String NODE_AUTO_CONFIRM = "nodeAutoConfirm";

    /**
     * 03:00 汇算补算：结果确认已完成但还没有最终得分
     */
    public static final String ASSESSMENT_CALC = "assessmentCalc";

    /**
     * 02:00 试用期员工考核数据更新
     */
    public static final String METRIC_DATA_UPDATE = "metricDataUpdate";

    /**
     * 03:00 转正标准状态与 AI 评估结果
     */
    public static final String STANDARD_STATUS = "standardStatus";

    /**
     * 06:00 转正自动发起
     */
    public static final String EMPLOYEE_LAUNCH = "employeeLaunch";

    /**
     * 08:00 事项催办：进行中/已超期环节按执行人汇总，同天同一接收人对同一员工只催一次
     */
    public static final String URGE = "urge";

    /**
     * 08:30 到期预警：即将到期与到期未发起，邮件通知员工本人，每天每类一封
     */
    public static final String PROBATION_WARNING = "probationWarning";

    /**
     * 通知补偿：本地消息表待投递/失败记录重投，指数退避，超限置死信（每 5 分钟）
     */
    public static final String NOTIFY_RETRY = "notifyRetry";

    /**
     * 导出文件过期清理：删除过期磁盘文件并推进任务状态（每小时）
     */
    public static final String EXPORT_CLEAN = "exportClean";

    /**
     * 分布式锁键前缀，完整键为 {@code job:{taskCode}}【设计 4.11】
     */
    public static final String LOCK_PREFIX = "job:";

    private JobTaskConst() {
    }

    /**
     * 拼装任务锁键
     *
     * @param taskCode 任务编码
     * @return 锁键
     */
    public static String lockKey(String taskCode) {
        return LOCK_PREFIX + taskCode;
    }
}
