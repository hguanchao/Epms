-- ============================================================
-- V4：通知记录菜单与权限码
-- 新增「通知记录」菜单（/notifications）与 probation:notify 按钮权限。
-- 幂等：id 固定，重复执行会因主键冲突失败（只应执行一次）。
-- ============================================================

SET NAMES utf8mb4;

INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000406, '000000', 2100000000000000400, '通知记录', 1, 'mail', '/notifications', 'views/NotifyLogView', NULL, 1, 0, 1, 1, 6, 1604755687527075842, '2026-11-22 22:40:00', '2026-11-22 22:40:00', 0);

INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000421, '000000', 2100000000000000406, '通知记录查看', 2, NULL, NULL, NULL, 'probation:notify', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-22 22:40:00', '2026-11-22 22:40:00', 0);
