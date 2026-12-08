-- ============================================================
-- V5：通知邮箱 + 参才推送落地表
-- 1) ep_employee.email：任职推送携带，祝贺信/预警邮件收件地址
-- 2) ep_metric_push：模拟参才渠道推送的落地表（QD-29 契约未定稿前，
--    用推送落库 + PushMetricSourceAdapter 打通取数链路）
-- ============================================================

ALTER TABLE `ep_employee`
    ADD COLUMN `email` varchar(128) NULL DEFAULT NULL COMMENT '员工邮箱，通知通道使用（任职推送携带）' AFTER `hrbp_name`;

ALTER TABLE `ep_staff`
    ADD COLUMN `email` varchar(128) NULL DEFAULT NULL COMMENT '邮箱，通知通道使用' AFTER `hrbp_name`;

CREATE TABLE `ep_metric_push` (
    `id` bigint NOT NULL COMMENT '数据id',
    `batch_no` varchar(64) NOT NULL COMMENT '推送批次号',
    `emp_id` varchar(64) NOT NULL COMMENT '基座员工ID',
    `metric_code` varchar(64) NOT NULL COMMENT '指标编码（对应 ep_metric_dict.metric_code）',
    `num_value` decimal(18, 4) NULL DEFAULT NULL COMMENT '数值值',
    `text_value` varchar(512) NULL DEFAULT NULL COMMENT '文本值',
    `excluded` tinyint NOT NULL DEFAULT 0 COMMENT '是否剔除 0否 1是（剔除写"不考核"）',
    `biz_date` date NOT NULL COMMENT '业务日期',
    `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
    `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
    `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_emp_metric_date` (`emp_id`, `metric_code`, `biz_date`),
    KEY `idx_batch` (`batch_no`),
    KEY `idx_metric_date` (`metric_code`, `biz_date`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '参才渠道推送落地表（模拟/真实共用）';
