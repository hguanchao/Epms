package com.epm.auth.service.impl;

import com.epm.auth.service.IAuthService;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.constant.SysConst;
import com.epm.common.core.exception.AuthException;
import com.epm.common.core.utils.CryptoUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.security.model.AuthInfo;
import com.epm.common.security.model.AuthUser;
import com.epm.common.security.utils.AuthUtil;
import com.epm.common.web.utils.WebUtil;
import com.epm.system.api.feign.ISystemFeign;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 密码认证
 */
@Service("password")
@RequiredArgsConstructor
public class PasswordAuthServiceImpl implements IAuthService {
    private final ISystemFeign systemFeign;

    @Override
    public AuthInfo login(String tenantId, String account, String password) {
        if (StrUtil.isBlank(tenantId)) {
            tenantId = WebUtil.getRequest().getHeader(SysConst.TENANT_ID);
        }
        AuthUtil.checkLoginLock(tenantId, account);
        AuthUser authUser = systemFeign.userAuth(tenantId, account);
        if (authUser == null || !CryptoUtil.bcryptMatches(password, authUser.getPassword())) {
            AuthUtil.loginLock(tenantId, account);
            throw new AuthException("账号或密码错误");
        }
        if (IntConst.ZERO.equals(authUser.getStatus())) {
            throw new AuthException("当前用户已被禁用");
        }
        AuthUtil.loginUnlock(tenantId, account);
        return AuthUtil.login(authUser);
    }
}
