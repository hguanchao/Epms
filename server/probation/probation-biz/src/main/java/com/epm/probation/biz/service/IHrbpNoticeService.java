package com.epm.probation.biz.service;

import com.epm.probation.api.entity.Employee;
import com.epm.probation.biz.domain.HrbpAlertType;

/**
 * HRBP 告警服务
 *
 * <p>收件人是员工 HRBP（`ep_employee.hrbp_id` → `ep_staff.email`），
 * 同类告警同一天同一员工只发一封（通知日志唯一键兜底）。
 * 缺 HRBP 或邮箱属于无法投递的永久失败，直接置死信便于治理主数据。
 */
public interface IHrbpNoticeService {

    /**
     * 发送 HRBP 告警
     *
     * <p>实现内部吞掉异常：告警失败绝不能影响发起/匹配主流程。
     *
     * @param employee 员工
     * @param type     告警类型
     * @param detail   详情（阻断原因、缺失项等）
     */
    void alert(Employee employee, HrbpAlertType type, String detail);
}
