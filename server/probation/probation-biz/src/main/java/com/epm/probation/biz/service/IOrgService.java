package com.epm.probation.biz.service;

import com.epm.probation.api.entity.Org;

import java.util.Collection;
import java.util.List;

/**
 * 组织树副本服务
 *
 * <p>只读：副本由基座同步任务维护，业务侧不写。对外只暴露按 deptId 取单条与批量两种，
 * 不提供「按条件查列表」——HRBP 上溯与部门前缀匹配都有自己的路径参数，走通用查询反而容易写错。
 */
public interface IOrgService {

    /**
     * 按部门ID查组织
     *
     * @param deptId 基座部门ID
     * @return 组织，不存在返回 null
     */
    Org findByDeptId(String deptId);

    /**
     * 批量按部门ID查组织
     *
     * @param deptIds 部门ID集合
     * @return 组织列表，入参为空时返回空列表
     */
    List<Org> listByDeptIds(Collection<String> deptIds);

    /**
     * 查部门及其所有下级部门ID
     *
     * <p>按物化路径 {@code dept_path LIKE '/1/12/%'} 实时解析，不使用会话快照——
     * 部门调整后路径会被同步任务整棵子树更新，旧快照会放行已调走的人【设计 8.2】。
     *
     * @param deptId 部门ID
     * @return 该部门及其子部门的ID列表；组织不存在时返回空列表
     */
    List<String> selfAndChildIds(String deptId);

    /**
     * 全部启用组织，按层级与同级排序
     */
    List<Org> listAll();
}
