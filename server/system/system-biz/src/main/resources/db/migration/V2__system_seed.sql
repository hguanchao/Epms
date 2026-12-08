-- ============================================================
-- 系统管理域初始数据
-- 账号：admin / 123456（BCrypt），首次登录后请立即修改
-- 说明：
--   1. 菜单（sys_menu）本期不预置，由自研前端按 EPMS 功能树配置后再落库；
--      admin 为超级管理员（is_super=1），权限校验短路，不受菜单缺失影响。
--   2. 部门仅作为后台管理组织，EPMS 的门店/HRBP 组织以基座推送为准。
-- ============================================================

SET NAMES utf8mb4;

-- ----------------------------
-- 租户
-- ----------------------------
INSERT INTO `sys_tenant` (id, code, name, status, create_user, create_time, update_user, update_time, is_deleted)
VALUES (1656127495437996034, '000000', '门店员工试用期转正系统', 1, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);

-- ----------------------------
-- 部门
-- ----------------------------
INSERT INTO `sys_dept` (id, tenant_id, parent_id, ancestors, code, name, status, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000100, '000000', 0, NULL, 'HQ', '总部', 1, 1, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_dept` (id, tenant_id, parent_id, ancestors, code, name, status, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000101, '000000', 2000000000000000100, '2000000000000000100', 'HR', '人力资源部', 1, 2, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_dept` (id, tenant_id, parent_id, ancestors, code, name, status, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000102, '000000', 2000000000000000100, '2000000000000000100', 'OPS', '门店运营中心', 1, 3, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_dept` (id, tenant_id, parent_id, ancestors, code, name, status, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000103, '000000', 2000000000000000101, '2000000000000000100,2000000000000000101', 'TD', '培训发展部', 1, 4, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);

-- ----------------------------
-- 岗位
-- ----------------------------
INSERT INTO `sys_post` (id, tenant_id, code, name, status, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000201, '000000', 'HRBP', '人力资源专员', 1, 1, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_post` (id, tenant_id, code, name, status, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000202, '000000', 'STORE_OPS', '门店运营主管', 1, 2, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_post` (id, tenant_id, code, name, status, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000203, '000000', 'TRAINER', '培训专员', 1, 3, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);

-- ----------------------------
-- 角色（admin 固定 id=0，超级管理员）
-- ----------------------------
INSERT INTO `sys_role` (id, tenant_id, code, name, data_scope, status, sort, remark, create_user, create_time, update_user, update_time, is_deleted)
VALUES (0, '000000', 'admin', '超级管理员', 1, 1, 1, '系统内置角色，不可删除', 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);

-- ----------------------------
-- 管理员账号 admin / 123456
-- ----------------------------
INSERT INTO `sys_user` (id, tenant_id, account, password, nickname, avatar, email, phone, birthday, gender, address, is_super, status, dept_id, post_id, oauth_id, create_user, create_time, update_user, update_time, is_deleted)
VALUES (1604755687527075842, '000000', 'admin', '$2a$10$knL2mPbV9ZvtIf.SBMR7DufOgGQr2YuGiKkdRkrivUKtnpBTAIobi', '超级管理员', NULL, NULL, NULL, NULL, 1, NULL, 1, 1, 2000000000000000101, 2000000000000000201, NULL, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);

INSERT INTO `sys_user_role` (user_id, role_id) VALUES (1604755687527075842, 0);

-- ----------------------------
-- 系统参数
-- ----------------------------
INSERT INTO `sys_config` (id, tenant_id, name, code, value, is_internal, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000401, '000000', '默认密码', 'SYS_DEFAULT_PASSWORD', '123456', 1, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_config` (id, tenant_id, name, code, value, is_internal, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000402, '000000', '登录图形验证码开关', 'SYS_LOGIN_CAPTCHA_ENABLED', 'true', 1, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_config` (id, tenant_id, name, code, value, is_internal, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000403, '000000', '登录失败锁定次数', 'SYS_LOGIN_FAIL_LIMIT', '5', 1, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_config` (id, tenant_id, name, code, value, is_internal, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000404, '000000', '登录失败锁定时长（分钟）', 'SYS_LOGIN_LOCK_MINUTES', '30', 1, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_config` (id, tenant_id, name, code, value, is_internal, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000405, '000000', '令牌有效期（分钟）', 'SYS_TOKEN_EXPIRE_MINUTES', '120', 1, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_config` (id, tenant_id, name, code, value, is_internal, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000406, '000000', '审计日志留存天数', 'SYS_AUDIT_RETAIN_DAYS', '180', 1, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);

-- ----------------------------
-- 字典
-- ----------------------------
INSERT INTO `sys_dict` (id, tenant_id, parent_id, code, label, value, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000300, '000000', 0, 'DISABLE', '禁用状态', NULL, 1, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_dict` (id, tenant_id, parent_id, code, label, value, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000310, '000000', 2000000000000000300, 'DISABLE', '未禁用', '1', 1, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_dict` (id, tenant_id, parent_id, code, label, value, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000311, '000000', 2000000000000000300, 'DISABLE', '已禁用', '0', 2, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_dict` (id, tenant_id, parent_id, code, label, value, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000301, '000000', 0, 'GENDER', '性别', NULL, 2, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_dict` (id, tenant_id, parent_id, code, label, value, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000320, '000000', 2000000000000000301, 'GENDER', '男', '1', 1, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
INSERT INTO `sys_dict` (id, tenant_id, parent_id, code, label, value, sort, create_user, create_time, update_user, update_time, is_deleted)
VALUES (2000000000000000321, '000000', 2000000000000000301, 'GENDER', '女', '2', 2, 1604755687527075842, '2026-11-21 10:00:00', 1604755687527075842, '2026-11-21 10:00:00', 0);
