-- ============================================================
-- EPMS 管理端菜单与权限码种子（V3）
-- 前端功能树已定型（web/src/router/index.ts），按树落库：
--   目录「试用期管理」+ 5 个菜单 + 10 个按钮权限码。
-- admin 为超管（is_super=1）权限校验短路，普通用户请在系统管理里配角色。
-- 幂等：id 固定，重复执行会因主键冲突失败，属预期（只应执行一次）。
-- ============================================================

SET NAMES utf8mb4;

-- 目录：试用期管理（path 留空，前端不渲染为可点击路由）
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000400, '000000', 0, '试用期管理', 0, 'layout-dashboard', NULL, NULL, NULL, 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);

-- 菜单
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000401, '000000', 2100000000000000400, '驾驶舱', 1, 'gauge', '/', 'views/DashboardView', NULL, 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000402, '000000', 2100000000000000400, '导出任务', 1, 'download', '/exports', 'views/ExportCenterView', NULL, 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000403, '000000', 2100000000000000400, '部门统计', 1, 'bar-chart-3', '/departments', 'views/DepartmentStatsView', NULL, 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000404, '000000', 2100000000000000400, '考核明细', 1, 'table-2', '/metric-details', 'views/MetricDetailView', NULL, 1, 0, 1, 1, 4, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000405, '000000', 2100000000000000400, '批量操作', 1, 'shuffle', '/batch-ops', 'views/BatchOpsView', NULL, 1, 0, 1, 1, 5, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);

-- 按钮权限码（perms 与后端 @PreAuthorize 一一对应，新增接口必须同步加行）
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000411, '000000', 2100000000000000401, '查看数据', 2, NULL, NULL, NULL, 'probation:view', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000412, '000000', 2100000000000000401, '数据调整', 2, NULL, NULL, NULL, 'probation:data', 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000413, '000000', 2100000000000000401, '人员调整', 2, NULL, NULL, NULL, 'probation:adjust', 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000414, '000000', 2100000000000000401, '延期转正', 2, NULL, NULL, NULL, 'probation:postpone', 1, 0, 1, 1, 4, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000415, '000000', 2100000000000000401, '事项催办', 2, NULL, NULL, NULL, 'probation:urge', 1, 0, 1, 1, 5, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000416, '000000', 2100000000000000401, '发起转正', 2, NULL, NULL, NULL, 'probation:launch', 1, 0, 1, 1, 6, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000417, '000000', 2100000000000000401, '批量方案调整', 2, NULL, NULL, NULL, 'probation:scheme', 1, 0, 1, 1, 7, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000418, '000000', 2100000000000000402, '导出任务', 2, NULL, NULL, NULL, 'probation:export', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000419, '000000', 2100000000000000403, '部门统计查看', 2, NULL, NULL, NULL, 'probation:dept', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000420, '000000', 2100000000000000404, '考核明细查看', 2, NULL, NULL, NULL, 'probation:metric', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-22 16:00:00', '2026-11-22 16:00:00', 0);
