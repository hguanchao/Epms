-- ============================================================
-- V6：通知投递可靠性（outbox + MQ ack）
-- 1) ep_notify_log 升级为本地消息表：状态机 0待投递 1成功 2失败待重试 3死信 4已投递待消费
-- 2) 新增 retry_count / next_retry_time / payload（消息快照，补偿重投用）
-- 3) 旧数据 status=0 原语义是"发送失败"，统一迁移为 2（失败待重试）
-- ============================================================

ALTER TABLE `ep_notify_log`
    ADD COLUMN `retry_count` int NOT NULL DEFAULT 0 COMMENT '已重试次数' AFTER `fail_reason`,
    ADD COLUMN `next_retry_time` datetime NULL DEFAULT NULL COMMENT '下次重试时间' AFTER `retry_count`,
    ADD COLUMN `payload` text NULL COMMENT '投递消息快照（JSON），补偿重投用' AFTER `next_retry_time`;

-- 先迁移旧值再改注释：旧实现 status=0 表示发送失败
UPDATE `ep_notify_log` SET `status` = 2 WHERE `status` = 0;

ALTER TABLE `ep_notify_log`
    MODIFY COLUMN `status` tinyint NOT NULL DEFAULT 0 COMMENT '0待投递 1成功 2失败待重试 3死信 4已投递待消费';

-- 补偿任务扫描：状态 + 下次重试时间
ALTER TABLE `ep_notify_log`
    ADD KEY `idx_status_retry` (`status`, `next_retry_time`);
