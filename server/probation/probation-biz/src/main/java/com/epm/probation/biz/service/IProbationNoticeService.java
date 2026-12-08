package com.epm.probation.biz.service;

import com.epm.probation.api.entity.Employee;
import com.epm.probation.biz.domain.NoticeContentBuilder.WarningKind;

/**
 * 试用期邮件通知（祝贺信 / 到期预警）
 *
 * <p>企微通道未定稿，M11 的这两类通知先走邮箱；两类通知与催办共用同一套
 * 本地消息表投递链路（先记账后投递，失败补偿重投）。
 * 邮件发送失败只记 FAILED，不回退业务状态。
 */
public interface IProbationNoticeService {

    /**
     * 祝贺信
     *
     * <p>幂等：已存在成功记录（notify_type=3）即跳过；失败记录允许重推。
     *
     * @param employee 员工（须含邮箱）
     */
    void sendCongratulation(Employee employee);

    /**
     * 到期预警
     *
     * <p>同一天同一员工同一类型只发一封（通知日志唯一键兜底）。
     *
     * @param employee   员工
     * @param kind       预警类型
     * @param remainDays 剩余天数（已到期传已过天数）
     * @return 发送结果
     */
    NoticeOutcome sendWarning(Employee employee, WarningKind kind, long remainDays);

    /**
     * 通知结果
     */
    enum NoticeOutcome {
        /**
         * 已发送
         */
        SENT,
        /**
         * 当天已发过，幂等跳过
         */
        SKIPPED,
        /**
         * 发送失败（含未维护邮箱）
         */
        FAILED
    }
}
