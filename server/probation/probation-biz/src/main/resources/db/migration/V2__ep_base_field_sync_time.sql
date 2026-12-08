-- ============================================================
-- 基座字段字典补「最近同步时间」
--
-- 用途：区分「基座推送」与「人工/审计改动」。update_time 两者都会刷新，
--      排查「字典是不是还在同步」时看不出结果，故单独留一列，只由
--      BaseFieldServiceImpl#sync 写入。
-- 兼容：可空列，存量数据为 NULL，不影响既有查询。
-- ============================================================

ALTER TABLE `ep_base_field`
    ADD COLUMN `sync_time` datetime NULL DEFAULT NULL COMMENT '最近同步时间' AFTER `status`;
