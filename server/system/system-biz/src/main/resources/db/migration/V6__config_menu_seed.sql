-- ============================================================
-- V6：配置管理菜单与权限码
-- 目录「配置管理」+ 5 个菜单 + 5 个按钮权限码。
-- 幂等：id 固定，重复执行会因主键冲突失败（只应执行一次）。
-- ============================================================

SET NAMES utf8mb4;

INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000600, '000000', 0, '配置管理', 0, 'sliders-horizontal', '/config', NULL, NULL, 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-23 10:10:00', '2026-11-23 10:10:00', 0);

INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000601, '000000', 2100000000000000600, '指标分类', 1, 'folder-tree', '/config/metric-categories', 'views/config/CategoryView', NULL, 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 10:10:00', '2026-11-23 10:10:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000602, '000000', 2100000000000000600, '指标库', 1, 'gauge', '/config/metrics', 'views/config/MetricView', NULL, 1, 0, 1, 1, 2, 1604755687527075842, '2026-11-23 10:10:00', '2026-11-23 10:10:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000603, '000000', 2100000000000000600, '模板分类', 1, 'folder-tree', '/config/template-categories', 'views/config/CategoryView', NULL, 1, 0, 1, 1, 3, 1604755687527075842, '2026-11-23 10:10:00', '2026-11-23 10:10:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000604, '000000', 2100000000000000600, '评估模板', 1, 'layout-template', '/config/templates', 'views/config/TemplateView', NULL, 1, 0, 1, 1, 4, 1604755687527075842, '2026-11-23 10:10:00', '2026-11-23 10:10:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000605, '000000', 2100000000000000600, '试用期方案', 1, 'workflow', '/config/schemes', 'views/config/SchemeView', NULL, 1, 0, 1, 1, 5, 1604755687527075842, '2026-11-23 10:10:00', '2026-11-23 10:10:00', 0);

INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000610, '000000', 2100000000000000601, '指标分类维护', 2, NULL, NULL, NULL, 'metric:category', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 10:10:00', '2026-11-23 10:10:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000611, '000000', 2100000000000000602, '指标维护', 2, NULL, NULL, NULL, 'metric:manage', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 10:10:00', '2026-11-23 10:10:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000612, '000000', 2100000000000000603, '模板分类维护', 2, NULL, NULL, NULL, 'template:category', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 10:10:00', '2026-11-23 10:10:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000613, '000000', 2100000000000000604, '模板维护', 2, NULL, NULL, NULL, 'template:manage', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 10:10:00', '2026-11-23 10:10:00', 0);
INSERT INTO `sys_menu` (id, tenant_id, parent_id, name, type, icon, path, component, perms, is_show, is_frame, is_cache, status, sort, create_user, create_time, update_time, is_deleted)
VALUES (2100000000000000614, '000000', 2100000000000000605, '方案维护', 2, NULL, NULL, NULL, 'scheme:manage', 1, 0, 1, 1, 1, 1604755687527075842, '2026-11-23 10:10:00', '2026-11-23 10:10:00', 0);
