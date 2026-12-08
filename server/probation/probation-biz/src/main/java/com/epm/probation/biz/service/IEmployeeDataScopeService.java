package com.epm.probation.biz.service;

import java.util.List;

/**
 * 管理端数据范围服务
 *
 * <p>EPMS 业务表的部门范围是基座字符串 ID，脚手架的 {@code AuthUser.dataDeptIds}
 * 是 {@code Set<Long>}（sys_dept.id），两者无法直接对应。本服务实时查 {@code ep_org}
 * 解析可见部门，不写会话快照、不吃旧路径【设计 8.2】。
 */
public interface IEmployeeDataScopeService {

    /**
     * 当前登录人可见的基座部门ID集合
     *
     * <p>超管返回 {@code null}（表示不加范围条件）；其余按「登录人 empId 对应员工的部门
     * 路径 + 子树」实时解析；映射不到时返回空列表（查不到任何数据，而非放行全部）。
     *
     * @return 可见部门ID；null 表示全部
     */
    List<String> visibleDeptIds();

    /**
     * 指定员工是否在可见范围内
     *
     * @param dataId 数据ID
     * @return true 表示可见
     */
    boolean canAccess(String dataId);
}
