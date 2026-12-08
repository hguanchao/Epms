package com.epm.system.biz.service;

import com.epm.common.jdbc.base.IService;
import com.epm.system.api.dto.RoleAuthorize;
import com.epm.system.api.entity.RoleDept;

public interface IRoleDeptService extends IService<RoleDept> {

    /**
     * 角色授权部门
     *
     * @param body 参数体
     * @return 是否成功
     */
    boolean authorizeDept(RoleAuthorize<Long, Long> body);
}
