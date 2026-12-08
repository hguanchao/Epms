package com.epm.probation.biz.service.impl;

import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.security.model.AuthUser;
import com.epm.common.security.utils.AuthUtil;
import com.epm.probation.biz.service.IEmployeeIdentityService;
import org.springframework.stereotype.Service;

/**
 * 当前登录人的员工身份实现
 */
@Service
public class EmployeeIdentityServiceImpl implements IEmployeeIdentityService {

    @Override
    public String currentEmpId() {
        AuthUser user = AuthUtil.getUser();
        if (user == null) {
            throw new ServiceException("未获取到登录用户，请重新登录");
        }
        if (StrUtil.isBlank(user.getEmpId())) {
            // 映射缺失属于配置问题，提示要指向可操作的动作，而不是笼统的「无权限」
            throw new ServiceException("当前账号未绑定基座员工ID，请联系管理员维护 sys_user.oauth_id");
        }
        return user.getEmpId();
    }

    @Override
    public String currentEmpName() {
        AuthUser user = AuthUtil.getUser();
        if (user == null) {
            return null;
        }
        return StrUtil.isNotBlank(user.getNickname()) ? user.getNickname() : user.getAccount();
    }
}
