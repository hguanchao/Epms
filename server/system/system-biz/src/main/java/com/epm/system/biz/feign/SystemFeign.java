package com.epm.system.biz.feign;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.utils.BeanUtil;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.NumUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.security.model.AuthPerm;
import com.epm.common.security.model.AuthUser;
import com.epm.system.api.entity.Role;
import com.epm.system.api.entity.RoleDept;
import com.epm.system.api.entity.User;
import com.epm.system.api.enums.DataScopeEnum;
import com.epm.system.api.feign.ISystemFeign;
import com.epm.system.api.vo.tree.MenuTree;
import com.epm.system.biz.service.IDeptService;
import com.epm.system.biz.service.IRoleDeptService;
import com.epm.system.biz.service.IUserRoleService;
import com.epm.system.biz.service.IUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 系统服务契约的服务端实现
 */
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class SystemFeign implements ISystemFeign {
    private final IUserService userService;
    private final IDeptService deptService;
    private final IUserRoleService userRoleService;
    private final IRoleDeptService roleDeptService;

    @Override
    public AuthUser userAuth(String tenantId, String account) {
        User user = userService.auth(tenantId, account);
        if (user == null) {
            return null;
        }
        AuthUser authUser = BeanUtil.copy(user, AuthUser.class);
        // oauth_id 存的是基座员工ID：业务侧判定环节执行人、本人查询都靠它，登录时一次性带入会话
        authUser.setEmpId(user.getOauthId());
        List<Role> userRoles = userRoleService.userRoles(CollUtil.asList(user.getId()));
        authUser.setRoleId(userRoles.stream().map(item -> StrUtil.toStr(item.getId())).collect(Collectors.joining(",")));
        List<MenuTree> permissions = userService.permissions(user.getTenantId(), user.getId(), user.getIsSuper());
        authUser.setPermissions(BeanUtil.copy(permissions, AuthPerm.class));
        fillDataScope(authUser, NumUtil.toLong(user.getDeptId()), userRoles);
        return authUser;
    }

    /**
     * 计算数据可见范围
     *
     * <p>登录时算一次随会话缓存，SQL 拦截器直接读快照，不在每次查询时回表。
     * 多角色取并集，任一角色可看全部即为全部。
     *
     * @param authUser 认证用户
     * @param deptId   部门id
     * @param roles    用户角色列表
     */
    private void fillDataScope(AuthUser authUser, Long deptId, List<Role> roles) {
        Set<Long> deptIds = new HashSet<>();
        Set<Long> customDeptIds = new HashSet<>();
        boolean self = false;
        for (Role role : roles) {
            DataScopeEnum scope = DataScopeEnum.of(role.getDataScope());
            if (scope == null) {
                continue;
            }
            switch (scope) {
                // 可看全部时其余角色不必再算，直接定稿返回
                case ALL -> {
                    authUser.setDataAll(true);
                    authUser.setDataSelf(false);
                    authUser.setDataDeptIds(Set.of());
                    return;
                }
                case CUSTOM -> customDeptIds.addAll(roleDeptService.listObjs(Wrappers.<RoleDept>lambdaQuery()
                        .select(RoleDept::getDeptId).eq(RoleDept::getRoleId, role.getId())));
                case DEPT -> Optional.ofNullable(deptId).ifPresent(deptIds::add);
                case DEPT_AND_CHILD -> Optional.ofNullable(deptId)
                        .ifPresent(id -> deptIds.addAll(deptService.selfAndChildIds(List.of(id))));
                case SELF -> self = true;
            }
        }
        if (!customDeptIds.isEmpty()) {
            deptIds.addAll(deptService.selfAndChildIds(List.copyOf(customDeptIds)));
        }
        authUser.setDataAll(false);
        authUser.setDataSelf(self);
        authUser.setDataDeptIds(deptIds);
    }
}
