package com.epm.system.biz.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.exception.AuthException;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.http.HttpStatus;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.common.security.utils.AuthUtil;
import com.epm.system.api.dto.RoleAuthorize;
import com.epm.system.api.entity.RoleDept;
import com.epm.system.biz.mapper.RoleDeptMapper;
import com.epm.system.biz.service.IRoleDeptService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class RoleDeptServiceImpl extends ServiceImpl<RoleDeptMapper, RoleDept> implements IRoleDeptService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean authorizeDept(RoleAuthorize<Long, Long> body) {
        if (!AuthUtil.isSuper()) {
            throw new AuthException(HttpStatus.FORBIDDEN);
        }
        List<Long> roleIds = body.getAuthorizedIds();
        List<Long> deptIds = body.getAuthorizeIds();
        if (CollUtil.isEmpty(roleIds)) {
            throw new ServiceException("请选择要授权的角色");
        }
        // 先清空再按新集合重建，空部门集合表示撤销该角色的全部部门授权
        remove(Wrappers.<RoleDept>lambdaQuery().in(RoleDept::getRoleId, roleIds));
        if (CollUtil.isEmpty(deptIds)) {
            return true;
        }
        List<RoleDept> roleDeptList = new ArrayList<>();
        deptIds.forEach(deptId -> roleIds.forEach(roleId -> roleDeptList.add(new RoleDept(roleId, deptId))));
        return saveBatch(roleDeptList);
    }
}
