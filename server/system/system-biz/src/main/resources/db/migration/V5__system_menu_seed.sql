-- ============================================================
-- V5：系统管理菜单与权限码
-- 目录「系统管理」+ 9 个菜单 + 33 个按钮权限码（与后端 @PreAuthorize 一一对应）。
-- 幂等：id 固定，重复执行会因主键冲突失败（只应执行一次）。
-- ============================================================

SET NAMES utf8mb4;

-- 目录
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000500, '000000', 0, '系统管理', 0, 'settings', '/system', NULL, NULL, 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);

-- 菜单
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000501, '000000', 2100000000000000500, '角色管理', 1, 'shield-check', '/system/roles', 'views/system/RoleView', NULL, 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000502, '000000', 2100000000000000500, '用户管理', 1, 'users', '/system/users', 'views/system/UserView', NULL, 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000503, '000000', 2100000000000000500, '菜单管理', 1, 'list-tree', '/system/menus', 'views/system/MenuView', NULL, 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000504, '000000', 2100000000000000500, '部门管理', 1, 'network', '/system/depts', 'views/system/DeptView', NULL, 1, 0, 1, 1, 4, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000505, '000000', 2100000000000000500, '岗位管理', 1, 'briefcase', '/system/posts', 'views/system/PostView', NULL, 1, 0, 1, 1, 5, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000506, '000000', 2100000000000000500, '字典管理', 1, 'book-open', '/system/dicts', 'views/system/DictView', NULL, 1, 0, 1, 1, 6, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000507, '000000', 2100000000000000500, '租户管理', 1, 'building-2', '/system/tenants', 'views/system/TenantView', NULL, 1, 0, 1, 1, 7, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000508, '000000', 2100000000000000500, '区域管理', 1, 'map', '/system/regions', 'views/system/RegionView', NULL, 1, 0, 1, 1, 8, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000509, '000000', 2100000000000000500, '参数配置', 1, 'sliders-horizontal', '/system/configs', 'views/system/ConfigView', NULL, 1, 0, 1, 1, 9, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);

-- 按钮权限：用户
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000510, '000000', 2100000000000000502, '用户查询', 2, NULL, NULL, NULL, 'system:user:pageList', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000511, '000000', 2100000000000000502, '用户编辑', 2, NULL, NULL, NULL, 'system:user:save', 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000512, '000000', 2100000000000000502, '用户删除', 2, NULL, NULL, NULL, 'system:user:deleted', 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000513, '000000', 2100000000000000502, '用户授权角色', 2, NULL, NULL, NULL, 'system:user:authorizeRole', 1, 0, 1, 1, 4, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000514, '000000', 2100000000000000502, '重置密码', 2, NULL, NULL, NULL, 'system:user:resetPassword', 1, 0, 1, 1, 5, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);

-- 按钮权限：角色
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000515, '000000', 2100000000000000501, '角色查询', 2, NULL, NULL, NULL, 'system:role:pageList', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000516, '000000', 2100000000000000501, '角色编辑', 2, NULL, NULL, NULL, 'system:role:save', 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000517, '000000', 2100000000000000501, '角色删除', 2, NULL, NULL, NULL, 'system:role:deleted', 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000518, '000000', 2100000000000000501, '授权菜单', 2, NULL, NULL, NULL, 'system:role:authorizeMenu', 1, 0, 1, 1, 4, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000519, '000000', 2100000000000000501, '授权数据范围', 2, NULL, NULL, NULL, 'system:role:authorizeDataScope', 1, 0, 1, 1, 5, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);

-- 按钮权限：菜单
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000520, '000000', 2100000000000000503, '菜单查询', 2, NULL, NULL, NULL, 'system:menu:treeList', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000521, '000000', 2100000000000000503, '菜单编辑', 2, NULL, NULL, NULL, 'system:menu:save', 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000522, '000000', 2100000000000000503, '菜单删除', 2, NULL, NULL, NULL, 'system:menu:deleted', 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);

-- 按钮权限：部门
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000523, '000000', 2100000000000000504, '部门查询', 2, NULL, NULL, NULL, 'system:dept:treeList', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000524, '000000', 2100000000000000504, '部门编辑', 2, NULL, NULL, NULL, 'system:dept:save', 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000525, '000000', 2100000000000000504, '部门删除', 2, NULL, NULL, NULL, 'system:dept:deleted', 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);

-- 按钮权限：岗位
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000526, '000000', 2100000000000000505, '岗位查询', 2, NULL, NULL, NULL, 'system:post:pageList', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000527, '000000', 2100000000000000505, '岗位编辑', 2, NULL, NULL, NULL, 'system:post:save', 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000528, '000000', 2100000000000000505, '岗位删除', 2, NULL, NULL, NULL, 'system:post:deleted', 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);

-- 按钮权限：字典
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000529, '000000', 2100000000000000506, '字典查询', 2, NULL, NULL, NULL, 'system:dict:treeList', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000530, '000000', 2100000000000000506, '字典编辑', 2, NULL, NULL, NULL, 'system:dict:save', 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000531, '000000', 2100000000000000506, '字典删除', 2, NULL, NULL, NULL, 'system:dict:deleted', 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);

-- 按钮权限：租户
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000532, '000000', 2100000000000000507, '租户查询', 2, NULL, NULL, NULL, 'system:tenant:pageList', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000533, '000000', 2100000000000000507, '租户编辑', 2, NULL, NULL, NULL, 'system:tenant:save', 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000534, '000000', 2100000000000000507, '租户删除', 2, NULL, NULL, NULL, 'system:tenant:deleted', 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);

-- 按钮权限：区域
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000535, '000000', 2100000000000000508, '区域查询', 2, NULL, NULL, NULL, 'system:region:treeList', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000536, '000000', 2100000000000000508, '区域编辑', 2, NULL, NULL, NULL, 'system:region:save', 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000537, '000000', 2100000000000000508, '区域删除', 2, NULL, NULL, NULL, 'system:region:deleted', 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);

-- 按钮权限：参数配置
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000538, '000000', 2100000000000000509, '参数查询', 2, NULL, NULL, NULL, 'system:config:pageList', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000539, '000000', 2100000000000000509, '参数编辑', 2, NULL, NULL, NULL, 'system:config:save', 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000540, '000000', 2100000000000000509, '参数删除', 2, NULL, NULL, NULL, 'system:config:deleted', 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-23 09:30:00', '2026-11-23 09:30:00', 0);
