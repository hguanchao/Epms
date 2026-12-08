package com.epm.probation.biz.service;

import com.epm.probation.api.entity.Staff;

import java.util.Collection;
import java.util.List;

/**
 * 员工副本服务
 *
 * <p>副本由基座每日同步维护（含邮箱，催办通知收件地址）。推送报文已带直属上级，
 * 这里只作为「组织树没配 HRBP」时的兜底来源。
 */
public interface IStaffService {

    /**
     * 按员工ID查员工副本
     *
     * @param empId 基座员工ID
     * @return 员工副本，不存在返回 null
     */
    Staff findByEmpId(String empId);

    /**
     * 按员工ID批量 upsert（员工同步任务/模拟推送共用）
     *
     * <p>以 {@code emp_id} 为业务唯一键：存在则更新姓名/部门/岗位/邮箱/HRBP/在职状态，
     * 不存在则插入。不删不搬，缺失字段保持原值。
     *
     * @param staffList 员工副本
     * @return 写入条数
     */
    int upsertAll(List<Staff> staffList);

    /**
     * 在职候选人列表
     *
     * <p>一期口径（M-07）：候选只按部门数据权限与在职状态收口，不猜候选人角色关系。
     * 超管传 {@code null} 表示不加部门条件；普通用户传空列表时返回空，不放行全部。
     *
     * @param deptIds 可见部门；null 表示全部
     * @param keyword 姓名或员工ID的模糊匹配，可空
     * @return 候选人列表
     */
    List<Staff> listActiveCandidates(Collection<String> deptIds, String keyword);
}
