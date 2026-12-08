-- ============================================================
-- 组织树补 HRBP 列
--
-- 需求 3.2：HRBP 由「每日定时从组织表取数，部门无 HRBP 时逐级向上级组织查找」，
-- 即 HRBP 挂在部门上，属组织维度而非员工维度。V1 建表时只落了 leader_id，
-- 漏了这两列，导致 4.1.2(7) 的逐级上溯无字段可查——只能退回员工表取一个
-- 已经摊平的 HRBP，上溯逻辑形同虚设。
-- ============================================================

ALTER TABLE `ep_org`
    ADD COLUMN `hrbp_id` varchar(64) NULL DEFAULT NULL COMMENT '部门HRBP ID，为空时沿 dept_path 向上查找' AFTER `leader_name`,
    ADD COLUMN `hrbp_name` varchar(64) NULL DEFAULT NULL COMMENT '部门HRBP名称' AFTER `hrbp_id`;
