-- ============================================================
-- 业务域表结构（ep_* / epm_*）
-- 来源：设计文档 6.2 表清单（35 张）+ 6.3 核心表 DDL
-- 执行方：epms-probation 启动时由 Flyway 执行（flyway_epm_history）
--
-- 架构：配置侧 3 张主表版本化（ep_metric/ep_template/ep_scheme），子表随父版本行 id 固化；
--      员工侧用 ep_emp_config_ref 钉住具体版本行 id，不再复制配置副本。
--
-- 与设计文档 6.3 的对齐说明（详见文档 6.7）：
--   1) 主键统一 bigint 雪花ID，不用 AUTO_INCREMENT —— 与脚手架 MyBatis-Plus assign_id 一致
--   2) 审计字段统一 create_user/create_time/update_user/update_time/is_deleted —— 复用 BaseEntity
--   3) ep_notify_log 唯一键扩为 (data_id, notify_type, biz_date, receiver_id)
--      —— 催办要求「同一接收人同天不重复」，原 (data_id, notify_type) 会误挡次日催办
-- ============================================================

SET NAMES utf8mb4;

-- ============================================================
-- 一、主数据副本（M01 接入，只读，不允许人工新增/编辑）
-- ============================================================

-- ----------------------------
-- ep_org 组织树副本
-- ----------------------------
CREATE TABLE `ep_org` (
  `id` bigint NOT NULL COMMENT '数据id',
  `dept_id` varchar(64) NOT NULL COMMENT '基座部门ID',
  `dept_name` varchar(128) NOT NULL COMMENT '部门名称',
  `parent_dept_id` varchar(64) NULL DEFAULT NULL COMMENT '上级部门ID，根为 0',
  `dept_path` varchar(512) NOT NULL COMMENT '物化路径，形如 /1/12/1203/',
  `dept_level` int NOT NULL DEFAULT 1 COMMENT '层级，根=1',
  `dept_category` varchar(32) NULL DEFAULT NULL COMMENT '部门类别：职能中心/大区/省区/一级营运区/二级营运区/大区办/省区办/营运区办/片区/门店/药厂/仓库/机动小组',
  `leader_id` varchar(64) NULL DEFAULT NULL COMMENT '部门负责人ID',
  `leader_name` varchar(64) NULL DEFAULT NULL COMMENT '部门负责人名称',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '同级排序',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1正常 0停用',
  `sync_time` datetime NULL DEFAULT NULL COMMENT '最近同步时间',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dept` (`dept_id`),
  KEY `idx_path` (`dept_path`),
  KEY `idx_category` (`dept_category`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '组织树副本';

-- ----------------------------
-- ep_staff 员工副本
-- ----------------------------
CREATE TABLE `ep_staff` (
  `id` bigint NOT NULL COMMENT '数据id',
  `emp_id` varchar(64) NOT NULL COMMENT '基座员工ID',
  `emp_name` varchar(64) NOT NULL COMMENT '员工姓名',
  `dept_id` varchar(64) NULL DEFAULT NULL COMMENT '部门ID',
  `dept_name` varchar(128) NULL DEFAULT NULL COMMENT '部门名称',
  `position_id` varchar(64) NULL DEFAULT NULL COMMENT '岗位ID',
  `position_name` varchar(128) NULL DEFAULT NULL COMMENT '岗位名称',
  `job_level` varchar(16) NULL DEFAULT NULL COMMENT '职等 L1~L14',
  `employment_type` varchar(32) NULL DEFAULT NULL COMMENT '用工类型：合同工/实习人员等',
  `post_status` varchar(32) NULL DEFAULT NULL COMMENT '岗位状态：试用期员工/考核期实习生/正式员工/已过考核期实习生等',
  `admin_staff_type` varchar(32) NULL DEFAULT NULL COMMENT '行政人员类别：行政人员/非行政人员',
  `trainee_type` varchar(32) NULL DEFAULT NULL COMMENT '管培生类型：一类/二类/三类',
  `leader_id` varchar(64) NULL DEFAULT NULL COMMENT '直属上级ID',
  `leader_name` varchar(64) NULL DEFAULT NULL COMMENT '直属上级名称',
  `hrbp_id` varchar(64) NULL DEFAULT NULL COMMENT 'HRBP ID，部门无 HRBP 时逐级向上取',
  `hrbp_name` varchar(64) NULL DEFAULT NULL COMMENT 'HRBP 名称',
  `entry_date` date NULL DEFAULT NULL COMMENT '入职日期',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1在职 0离职',
  `sync_time` datetime NULL DEFAULT NULL COMMENT '最近同步时间',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_emp` (`emp_id`),
  KEY `idx_dept` (`dept_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '员工副本';

-- ----------------------------
-- ep_push_log 任职推送受理与处理日志
-- ----------------------------
CREATE TABLE `ep_push_log` (
  `id` bigint NOT NULL COMMENT '数据id',
  `assign_record_id` varchar(64) NOT NULL COMMENT '任职记录ID，幂等键',
  `emp_id` varchar(64) NOT NULL COMMENT '员工ID',
  `push_type` tinyint NOT NULL DEFAULT 1 COMMENT '1新增 2更新',
  `payload` json NULL COMMENT '原始推送报文，留存追溯',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1待处理 2成功 3失败 4忽略',
  `fail_reason` varchar(500) NULL DEFAULT NULL COMMENT '失败原因',
  `retry_count` int NOT NULL DEFAULT 0 COMMENT '人工重试次数',
  `receive_time` datetime NOT NULL COMMENT '受理时间',
  `process_time` datetime NULL DEFAULT NULL COMMENT '处理完成时间',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_assign` (`assign_record_id`),
  KEY `idx_emp` (`emp_id`),
  KEY `idx_status_time` (`status`, `receive_time`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '任职推送日志';

-- ============================================================
-- 二、配置侧（指标 → 模板 → 方案）
-- ============================================================

-- ----------------------------
-- ep_metric_category 指标分类
-- ----------------------------
CREATE TABLE `ep_metric_category` (
  `id` bigint NOT NULL COMMENT '数据id',
  `parent_id` bigint NOT NULL DEFAULT 0 COMMENT '父分类ID，根为 0',
  `category_name` varchar(20) NOT NULL COMMENT '分类名称，≤20 字',
  `level` tinyint NOT NULL DEFAULT 1 COMMENT '层级，根=1',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '同级排序',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_parent_name` (`parent_id`, `category_name`),
  KEY `idx_status` (`status`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '指标分类';

-- ----------------------------
-- ep_metric_dict 40 项考核数据口径字典（只读，仅后台展示）
-- ----------------------------
CREATE TABLE `ep_metric_dict` (
  `id` bigint NOT NULL COMMENT '数据id',
  `metric_code` varchar(64) NOT NULL COMMENT '考核数据编码，规则/标准/传值均引用此值',
  `metric_name` varchar(50) NOT NULL COMMENT '考核数据名称，Prompt 中原样引用',
  `display_name` varchar(100) NULL DEFAULT NULL COMMENT '页面展示文案',
  `category` varchar(32) NOT NULL COMMENT '分类：培训/业绩/参才认证/参测测评/人才评估/参课培训',
  `data_type` tinyint NOT NULL DEFAULT 1 COMMENT '1数值 2文本',
  `unit` varchar(16) NULL DEFAULT NULL COMMENT '单位，如 %、分、次',
  `fetch_mode` varchar(64) NULL DEFAULT NULL COMMENT '获取方式，如 定时取数/接口同步/人工',
  `caliber` varchar(2000) NULL DEFAULT NULL COMMENT '数据口径说明，以《考核数据口径》为唯一权威',
  `update_timing` varchar(64) NULL DEFAULT NULL COMMENT '更新时机，如 每日/每月1号/每月7号',
  `source_system` varchar(32) NULL DEFAULT NULL COMMENT '来源系统：基座/参才/参测/数仓',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '展示排序',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`metric_code`),
  KEY `idx_category` (`category`, `sort_no`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '考核数据口径字典';

-- ----------------------------
-- ep_metric 试用期指标（版本化：编辑即新增版本，历史版本只读）
-- ----------------------------
CREATE TABLE `ep_metric` (
  `id` bigint NOT NULL COMMENT '数据id，每个版本一行',
  `config_key` varchar(64) NOT NULL COMMENT '指标稳定标识，跨版本不变，对外引用用它',
  `version` int NOT NULL DEFAULT 1 COMMENT '版本号，从 1 递增',
  `is_current` tinyint NULL DEFAULT 1 COMMENT '当前版=1，历史版=NULL；唯一索引据此保证只一个当前版',
  `category_id` bigint NOT NULL COMMENT '分类ID',
  `metric_type` tinyint NOT NULL COMMENT '1评估项 2加分项 3减分项',
  `metric_name` varchar(50) NOT NULL COMMENT '指标名称，仅当前版要求全局唯一，历史版保留原名',
  `metric_desc` varchar(1000) NULL DEFAULT NULL COMMENT '指标说明，≤1000 字',
  `eval_mode` varchar(16) NOT NULL DEFAULT 'QUANT' COMMENT '评估方式，本期锁定 QUANT 定量',
  `score_mode` varchar(16) NOT NULL DEFAULT 'AUTO' COMMENT '计分方式，本期锁定 AUTO 自动计算',
  `score_cap` int NOT NULL DEFAULT 100 COMMENT '计分上限=规则最大分值，最大 999',
  `improvement_suggestion` varchar(1000) NULL DEFAULT NULL COMMENT '低分改进建议，AI Prompt 来源',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1启用 0停用，仅当前版有意义',
  `ref_count` int NOT NULL DEFAULT 0 COMMENT '被当前版模板引用次数',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_key_current` (`config_key`, `is_current`),
  -- 指标名称全局唯一只约束当前版：历史版 is_current 为 NULL，唯一索引不把多个 NULL 视为重复
  UNIQUE KEY `uk_name_current` (`metric_name`, `is_current`),
  KEY `idx_category` (`category_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '试用期指标（版本化）';

-- ----------------------------
-- ep_metric_score_rule 得分规则头（最多 10 条）
-- ----------------------------
CREATE TABLE `ep_metric_score_rule` (
  `id` bigint NOT NULL COMMENT '数据id',
  `metric_id` bigint NOT NULL COMMENT '指标ID',
  `rule_seq` int NOT NULL COMMENT '规则序号，1 优先级最高',
  `satisfy_mode` tinyint NOT NULL DEFAULT 1 COMMENT '1全部（且） 2任一（或）',
  `score` int NOT NULL COMMENT '该规则得分，0~999',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_metric_rule` (`metric_id`, `rule_seq`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '指标得分规则';

-- ----------------------------
-- ep_metric_score_cond 得分规则条件
-- ----------------------------
CREATE TABLE `ep_metric_score_cond` (
  `id` bigint NOT NULL COMMENT '数据id',
  `rule_id` bigint NOT NULL COMMENT '规则ID',
  `metric_code` varchar(64) NOT NULL COMMENT '关联考核数据编码',
  `operator` varchar(8) NOT NULL COMMENT 'GT/LT/EQ/NE/GE/LE/TEXT_EQ/TEXT_NE',
  `threshold_num` decimal(18,4) NULL DEFAULT NULL COMMENT '数值阈值',
  `threshold_text` varchar(128) NULL DEFAULT NULL COMMENT '文本阈值',
  `cond_seq` int NOT NULL COMMENT '条件序号',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rule_cond` (`rule_id`, `cond_seq`),
  KEY `idx_metric_code` (`metric_code`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '指标得分规则条件';

-- ----------------------------
-- ep_template_category 模板分类
-- ----------------------------
CREATE TABLE `ep_template_category` (
  `id` bigint NOT NULL COMMENT '数据id',
  `parent_id` bigint NOT NULL DEFAULT 0 COMMENT '父分类ID，根为 0',
  `category_name` varchar(20) NOT NULL COMMENT '分类名称，≤20 字',
  `level` tinyint NOT NULL DEFAULT 1 COMMENT '层级，根=1',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '同级排序',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_parent_name` (`parent_id`, `category_name`),
  KEY `idx_status` (`status`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '模板分类';

-- ----------------------------
-- ep_template 评估模板（版本化）
-- ----------------------------
CREATE TABLE `ep_template` (
  `id` bigint NOT NULL COMMENT '数据id，每个版本一行',
  `config_key` varchar(64) NOT NULL COMMENT '模板稳定标识，取值与 template_code 相同',
  `version` int NOT NULL DEFAULT 1 COMMENT '版本号，从 1 递增',
  `is_current` tinyint NULL DEFAULT 1 COMMENT '当前版=1，历史版=NULL',
  `template_code` varchar(32) NOT NULL COMMENT '模板编码，系统自动生成，界面展示用',
  `category_id` bigint NOT NULL COMMENT '模板分类ID（ep_template_category.id）',
  `template_name` varchar(50) NOT NULL COMMENT '模板名称，≤50 字',
  `description` varchar(1000) NULL DEFAULT NULL COMMENT '项目说明，≤1000 字',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1启用 0停用，仅当前版有意义',
  `ref_count` int NOT NULL DEFAULT 0 COMMENT '被当前版方案引用次数',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_key_current` (`config_key`, `is_current`),
  KEY `idx_code` (`template_code`),
  KEY `idx_category` (`category_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '评估模板（版本化）';

-- ----------------------------
-- ep_template_node 模板环节（仅目标确认/结果确认）
-- ----------------------------
CREATE TABLE `ep_template_node` (
  `id` bigint NOT NULL COMMENT '数据id',
  `template_id` bigint NOT NULL COMMENT '模板版本行id（ep_template.id）',
  `node_type` tinyint NOT NULL COMMENT '1目标确认 2结果确认',
  `executor_type` tinyint NOT NULL COMMENT '1被评估人 2领航员 3直属上级 4HRBP 5指定人员',
  `executor_id` varchar(64) NULL DEFAULT NULL COMMENT '指定人员ID，executor_type=5 时必填',
  `executor_name` varchar(64) NULL DEFAULT NULL COMMENT '指定人员名称',
  `notify_targets` varchar(32) NULL DEFAULT NULL COMMENT '完成通知对象，逗号分隔 1被评估人 2领航员 3直属上级 4HRBP',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '环节顺序',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_template_node` (`template_id`, `node_type`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '模板环节';

-- ----------------------------
-- ep_template_metric 模板指标
-- ----------------------------
CREATE TABLE `ep_template_metric` (
  `id` bigint NOT NULL COMMENT '数据id',
  `template_id` bigint NOT NULL COMMENT '模板版本行id（ep_template.id）',
  `metric_id` bigint NOT NULL COMMENT '指标版本行id（ep_metric.id），即模板引用的指标版本',
  `weight` decimal(5,2) NULL DEFAULT NULL COMMENT '权重%，仅评估项有值；常规区权重和须=100',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序，常规区与加减分区各自独立',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_template_metric` (`template_id`, `metric_id`),
  KEY `idx_metric` (`metric_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '模板指标';

-- ----------------------------
-- ep_base_field 基座转正表单字段字典
-- ----------------------------
CREATE TABLE `ep_base_field` (
  `id` bigint NOT NULL COMMENT '数据id',
  `field_key` varchar(64) NOT NULL COMMENT '基座字段标识，流程发起时按此取值传参',
  `field_name` varchar(128) NOT NULL COMMENT '字段名称，界面展示',
  `data_type` tinyint NOT NULL DEFAULT 1 COMMENT '1数值 2文本 3日期',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '展示排序',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_field_key` (`field_key`),
  KEY `idx_status_sort` (`status`, `sort_no`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '基座转正表单字段字典';

-- ----------------------------
-- ep_scheme 试用期方案（版本化）
-- ----------------------------
CREATE TABLE `ep_scheme` (
  `id` bigint NOT NULL COMMENT '数据id，每个版本一行',
  `config_key` varchar(64) NOT NULL COMMENT '方案稳定标识，取值与 scheme_code 相同',
  `version` int NOT NULL DEFAULT 1 COMMENT '版本号，从 1 递增',
  `is_current` tinyint NULL DEFAULT 1 COMMENT '当前版=1，历史版=NULL',
  `scheme_code` varchar(32) NOT NULL COMMENT '方案编码，系统自动生成，界面展示用',
  `scheme_name` varchar(50) NOT NULL COMMENT '方案名称，≤50 字',
  `description` varchar(200) NULL DEFAULT NULL COMMENT '说明，≤200 字',
  `scheme_type` tinyint NOT NULL COMMENT '1试用期转正 2实习生通过考核期',
  `priority` int NOT NULL DEFAULT 1 COMMENT '优先级，数值越大越先匹配',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1启用 0停用，仅当前版有意义',
  `apply_days` int NOT NULL COMMENT '转正前 X 天发起申请',
  `pass_months` int NULL DEFAULT NULL COMMENT '实习生：入职后 N 个月通过考核期',
  `navigator_mode` tinyint NOT NULL DEFAULT 1 COMMENT '领航员 1自动匹配 2人工分配',
  `navigator_type` tinyint NOT NULL DEFAULT 1 COMMENT '1直属上级 2指定人员 3HRBP；自动匹配取 1/2，人工分配取 1/3',
  `navigator_id` varchar(64) NULL DEFAULT NULL COMMENT '指定领航员ID',
  `navigator_name` varchar(64) NULL DEFAULT NULL COMMENT '指定领航员名称，与 id 同时写入，列表页不必再查人员中心',
  `assess_enabled` tinyint NOT NULL DEFAULT 0 COMMENT '是否启用试用期评估事项',
  `template_id` bigint NULL DEFAULT NULL COMMENT '评估模板版本行id（ep_template.id）',
  `ai_eval_enabled` tinyint NOT NULL DEFAULT 0 COMMENT 'AI 评价开关，默认关闭',
  `ref_count` int NOT NULL DEFAULT 0 COMMENT '被员工引用数，仅当前版统计',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_key_current` (`config_key`, `is_current`),
  KEY `idx_code` (`scheme_code`),
  KEY `idx_type_priority` (`scheme_type`, `status`, `priority`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '试用期方案（版本化）';

-- ----------------------------
-- ep_scheme_scope 方案适用人群条件
-- ----------------------------
CREATE TABLE `ep_scheme_scope` (
  `id` bigint NOT NULL COMMENT '数据id',
  `scheme_id` bigint NOT NULL COMMENT '方案ID',
  `scope_type` tinyint NOT NULL COMMENT '1部门 2剔除部门 3部门类别 4岗位 5职等 6行政人员类别 7管培生类型',
  `scope_values` json NOT NULL COMMENT '取值数组；部门/岗位存ID，类别/职等存枚举值',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  KEY `idx_scheme_type` (`scheme_id`, `scope_type`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '方案适用人群条件';

-- ----------------------------
-- ep_scheme_node_time 方案节点时间偏移
-- ----------------------------
CREATE TABLE `ep_scheme_node_time` (
  `id` bigint NOT NULL COMMENT '数据id',
  `scheme_id` bigint NOT NULL COMMENT '方案ID',
  `node_type` tinyint NOT NULL COMMENT '1目标确认 2结果确认',
  `offset_base` tinyint NOT NULL COMMENT '基准 1入职日期 2预计转正日期',
  `start_offset` int NOT NULL COMMENT '开始偏移天数，0 及正整数',
  `end_offset` int NOT NULL COMMENT '截止偏移天数，0 及正整数',
  `remind_enabled` tinyint NOT NULL DEFAULT 1 COMMENT '截止前是否每日催办',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_scheme_node` (`scheme_id`, `node_type`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '方案节点时间偏移';

-- ----------------------------
-- ep_scheme_standard 方案转正标准（最多 10 条，条间为且）
-- ----------------------------
CREATE TABLE `ep_scheme_standard` (
  `id` bigint NOT NULL COMMENT '数据id',
  `scheme_id` bigint NOT NULL COMMENT '方案ID',
  `seq_no` int NOT NULL COMMENT '标准序号',
  `satisfy_mode` tinyint NOT NULL DEFAULT 1 COMMENT '同一标准内 1全部（且） 2任一（或）',
  `standard_text` varchar(500) NOT NULL COMMENT '自动生成的标准文案',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_scheme_seq` (`scheme_id`, `seq_no`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '方案转正标准';

-- ----------------------------
-- ep_scheme_standard_cond 方案标准条件
-- ----------------------------
CREATE TABLE `ep_scheme_standard_cond` (
  `id` bigint NOT NULL COMMENT '数据id',
  `standard_id` bigint NOT NULL COMMENT '标准ID',
  `metric_code` varchar(64) NOT NULL COMMENT '关联考核数据编码',
  `operator` varchar(8) NOT NULL COMMENT 'GT/LT/EQ/NE/GE/LE/TEXT_EQ/TEXT_NE',
  `threshold_num` decimal(18,4) NULL DEFAULT NULL COMMENT '数值阈值',
  `threshold_text` varchar(128) NULL DEFAULT NULL COMMENT '文本阈值',
  `cond_seq` int NOT NULL COMMENT '条件序号',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_std_cond` (`standard_id`, `cond_seq`),
  KEY `idx_metric_code` (`metric_code`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '方案标准条件';

-- ----------------------------
-- ep_scheme_value_map 方案流程传值映射
-- ----------------------------
CREATE TABLE `ep_scheme_value_map` (
  `id` bigint NOT NULL COMMENT '数据id',
  `scheme_id` bigint NOT NULL COMMENT '方案ID',
  `metric_code` varchar(64) NOT NULL COMMENT '考核数据编码',
  `base_field_key` varchar(64) NOT NULL COMMENT '基座字段标识，保存时校验存在',
  `base_field_name` varchar(128) NOT NULL COMMENT '基座字段名称',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '排序',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_scheme_metric` (`scheme_id`, `metric_code`),
  UNIQUE KEY `uk_scheme_field` (`scheme_id`, `base_field_key`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '方案流程传值映射';

-- ============================================================
-- 三、执行侧（配置钉版本，执行态独立；与配置侧不建外键）
-- ============================================================

-- ----------------------------
-- ep_employee 试用期员工主档
-- ----------------------------
CREATE TABLE `ep_employee` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL COMMENT '数据ID=开始任职记录ID_员工ID',
  `emp_id` varchar(64) NOT NULL COMMENT '员工ID',
  `emp_name` varchar(64) NOT NULL COMMENT '员工姓名',
  `start_assign_id` varchar(64) NOT NULL COMMENT '试用期开始任职记录ID',
  `end_assign_id` varchar(64) NULL DEFAULT NULL COMMENT '试用期结束任职记录ID',
  `link_assign_id` varchar(64) NOT NULL COMMENT '最近一次更新关联任职记录ID',
  `start_date` date NOT NULL COMMENT '试用期开始日期',
  `end_date` date NULL DEFAULT NULL COMMENT '试用期结束日期',
  `dept_id` varchar(64) NOT NULL COMMENT '部门ID',
  `dept_name` varchar(128) NOT NULL COMMENT '部门名称',
  `dept_path` varchar(512) NOT NULL COMMENT '物化路径 /1/12/1203/',
  `dept_category` varchar(32) NULL DEFAULT NULL COMMENT '部门类别',
  `position_id` varchar(64) NULL DEFAULT NULL COMMENT '岗位ID',
  `position_name` varchar(128) NULL DEFAULT NULL COMMENT '岗位名称',
  `job_level` varchar(16) NULL DEFAULT NULL COMMENT '职等',
  `employment_type` varchar(32) NULL DEFAULT NULL COMMENT '用工类型',
  `post_status` varchar(32) NULL DEFAULT NULL COMMENT '岗位状态',
  `change_event` varchar(32) NULL DEFAULT NULL COMMENT '变动事件',
  `trainee_type` varchar(32) NULL DEFAULT NULL COMMENT '管培生类型',
  `admin_staff_type` varchar(32) NULL DEFAULT NULL COMMENT '行政人员类别',
  `leader_id` varchar(64) NULL DEFAULT NULL COMMENT '直属上级ID',
  `leader_name` varchar(64) NULL DEFAULT NULL COMMENT '直属上级名称',
  `hrbp_id` varchar(64) NULL DEFAULT NULL COMMENT 'HRBP ID',
  `hrbp_name` varchar(64) NULL DEFAULT NULL COMMENT 'HRBP 名称',
  `scheme_id` bigint NULL DEFAULT NULL COMMENT '方案版本行id（ep_scheme.id）',
  `scheme_type` tinyint NULL DEFAULT NULL COMMENT '1试用期转正 2实习生通过考核期',
  `match_type` tinyint NULL DEFAULT NULL COMMENT '1自动 2指定 3重新匹配',
  `match_status` tinyint NOT NULL DEFAULT 0 COMMENT '0待匹配 1成功 2异常',
  `match_time` datetime NULL DEFAULT NULL COMMENT '匹配时间',
  `navigator_id` varchar(64) NULL DEFAULT NULL COMMENT '领航员ID',
  `navigator_name` varchar(64) NULL DEFAULT NULL COMMENT '领航员名称',
  `expected_regular_date` date NULL DEFAULT NULL COMMENT '预计转正日期',
  `apply_date` date NULL DEFAULT NULL COMMENT '转正申请时间（留存）',
  `verify_date` date NULL DEFAULT NULL COMMENT '自动校验日（留存）',
  `assess_required` tinyint NOT NULL DEFAULT 0 COMMENT '是否需要试用期评估',
  `ai_eval_enabled` tinyint NOT NULL DEFAULT 0 COMMENT 'AI 评价是否开启',
  `probation_status` tinyint NOT NULL DEFAULT 1 COMMENT '1试用中 2已通过 3未通过',
  `assessment_status` tinyint NULL DEFAULT NULL COMMENT '1方案匹配异常 2不涉及 3评估中 4已完成',
  `verify_status` tinyint NOT NULL DEFAULT 1 COMMENT '1待验证 2正常 3异常',
  `verify_detail` json NULL COMMENT '两次校验明细与缺失项',
  `flow_status` tinyint NOT NULL DEFAULT 1 COMMENT '1待发起 2发起失败 3待提交 4审批中 5待生效 6已生效 7生效失败 8已删除',
  `bill_id` varchar(64) NULL DEFAULT NULL COMMENT '基座单据ID',
  `bill_code` varchar(64) NULL DEFAULT NULL COMMENT '基座单据编码',
  `launch_time` datetime NULL DEFAULT NULL COMMENT '发起时间',
  `callback_time` datetime NULL DEFAULT NULL COMMENT '最近回传时间',
  `ai_summary_status` tinyint NOT NULL DEFAULT 1 COMMENT '1未总结 2总结中 3已总结 4总结失败 5不涉及',
  `ai_fail_reason` tinyint NULL DEFAULT NULL COMMENT '1传输异常 2超时 3不可用 4内容非法',
  `ai_result` tinyint NOT NULL DEFAULT 4 COMMENT '1通过 2不通过 3不涉及 4未评估',
  `final_score` decimal(10,2) NULL DEFAULT NULL COMMENT '最终得分',
  `score_time` datetime NULL DEFAULT NULL COMMENT '出分时间',
  `version` int NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_data_id` (`data_id`),
  UNIQUE KEY `uk_start_emp` (`start_assign_id`, `emp_id`),
  KEY `idx_probation_flow` (`probation_status`, `flow_status`),
  KEY `idx_expected` (`expected_regular_date`),
  KEY `idx_dept` (`dept_path`),
  KEY `idx_scheme` (`scheme_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '试用期员工主档';

-- ----------------------------
-- ep_emp_item 员工事项快照
-- ----------------------------
CREATE TABLE `ep_emp_item` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL COMMENT '数据ID',
  `item_type` tinyint NOT NULL COMMENT '1带教计划制定 2试用期评估 3门店学习',
  `template_id` bigint NULL DEFAULT NULL COMMENT '模板版本行id（ep_template.id），仅试用期评估有值',
  `item_status` tinyint NOT NULL DEFAULT 1 COMMENT '1未开始 2进行中 3已完成 4已终止',
  `final_score` decimal(10,2) NULL DEFAULT NULL COMMENT '事项最终得分，非空即视为已出分（冻结判定依据）',
  `score_time` datetime NULL DEFAULT NULL COMMENT '出分时间',
  `final_accounted` tinyint NOT NULL DEFAULT 0 COMMENT '终评内部记账完成 1是；不生成环节记录',
  `complete_time` datetime NULL DEFAULT NULL COMMENT '完成时间',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_data_item` (`data_id`, `item_type`),
  KEY `idx_status` (`item_status`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '员工事项';

-- ----------------------------
-- ep_emp_node 员工环节快照
-- ----------------------------
CREATE TABLE `ep_emp_node` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL COMMENT '数据ID',
  `item_id` bigint NOT NULL COMMENT '事项ID',
  `node_type` tinyint NOT NULL COMMENT '1目标确认 2结果确认',
  `seq_no` int NOT NULL COMMENT '环节顺序',
  `executor_type` tinyint NOT NULL COMMENT '1被评估人 2领航员 3直属上级 4HRBP 5指定人员',
  `executor_id` varchar(64) NULL DEFAULT NULL COMMENT '执行人ID',
  `executor_name` varchar(64) NULL DEFAULT NULL COMMENT '执行人名称',
  `start_date` date NOT NULL COMMENT '开始日期，生成即固化',
  `end_date` date NOT NULL COMMENT '截止日期，生成即固化',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1待开始 2进行中 3已超期 4已完成 5已终止',
  `complete_time` datetime NULL DEFAULT NULL COMMENT '完成时间',
  `complete_mode` tinyint NULL DEFAULT NULL COMMENT '1人工 2自动',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_data_node` (`data_id`, `node_type`),
  KEY `idx_status_end` (`status`, `end_date`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '员工环节';

-- ----------------------------
-- ep_emp_key_metric 关键考核数据集合（三类去重）
-- ----------------------------
CREATE TABLE `ep_emp_key_metric` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL COMMENT '数据ID',
  `metric_code` varchar(64) NOT NULL COMMENT '考核数据编码',
  `source_types` varchar(16) NOT NULL COMMENT '来源集合 1指标计算 2转正标准 4流程传值，如 1,2',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '按来源组排序：标准<指标<传值',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_data_metric` (`data_id`, `metric_code`),
  KEY `idx_data_sort` (`data_id`, `sort_no`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '关键考核数据集合';

-- ----------------------------
-- ep_emp_metric_value 考核数据值（40 项长表）
-- ----------------------------
CREATE TABLE `ep_emp_metric_value` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL COMMENT '数据ID',
  `metric_code` varchar(64) NOT NULL COMMENT '考核数据编码',
  `num_value` decimal(18,4) NULL DEFAULT NULL COMMENT '数值类取值',
  `text_value` varchar(128) NULL DEFAULT NULL COMMENT '文本类取值，含“不考核”',
  `has_value` tinyint NOT NULL DEFAULT 0 COMMENT '1有值 0空值',
  `value_source` tinyint NOT NULL DEFAULT 1 COMMENT '1同步 2人工调整',
  `data_period` varchar(16) NULL DEFAULT NULL COMMENT '数据期间 yyyy-MM / yyyy-MM-dd',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_data_metric` (`data_id`, `metric_code`),
  KEY `idx_metric` (`metric_code`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '试用期员工考核数据（40项长表）';

-- ----------------------------
-- ep_emp_assessment 员工汇算结果
-- ----------------------------
CREATE TABLE `ep_emp_assessment` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL COMMENT '数据ID',
  `eval_score` decimal(10,2) NOT NULL DEFAULT 0 COMMENT '评估项总分',
  `bonus_score` decimal(10,2) NOT NULL DEFAULT 0 COMMENT '加分项总分',
  `deduct_score` decimal(10,2) NOT NULL DEFAULT 0 COMMENT '减分项总分',
  `final_score` decimal(10,2) NOT NULL DEFAULT 0 COMMENT '最终得分',
  `calc_time` datetime NOT NULL COMMENT '计算时间',
  `calc_source` tinyint NOT NULL COMMENT '1环节完成 2定时补算 3发起前重算',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_data` (`data_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '员工汇算结果';

-- ----------------------------
-- ep_emp_ai_summary AI 总结结果
-- ----------------------------
CREATE TABLE `ep_emp_ai_summary` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL COMMENT '数据ID',
  `summary_status` tinyint NOT NULL COMMENT '1未总结 2总结中 3已总结 4总结失败 5不涉及',
  `fail_reason` tinyint NULL DEFAULT NULL COMMENT '1传输异常 2超时 3不可用 4内容非法',
  `content` mediumtext NULL COMMENT 'AI 评价全文',
  `content_source` tinyint NULL DEFAULT NULL COMMENT '1模型生成 2规则兜底',
  `model_code` varchar(64) NULL DEFAULT NULL COMMENT '模型标识',
  `prompt_version` varchar(16) NULL DEFAULT NULL COMMENT 'Prompt 模板版本',
  `prompt_tokens` int NULL DEFAULT NULL COMMENT '输入 token',
  `completion_tokens` int NULL DEFAULT NULL COMMENT '输出 token',
  `cost_ms` int NULL DEFAULT NULL COMMENT '调用耗时 ms',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_data` (`data_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = 'AI 总结结果';

-- ----------------------------
-- ep_node_record 流程记录（时间轴，仅记人工与终止动作）
-- ----------------------------
CREATE TABLE `ep_node_record` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL COMMENT '数据ID',
  `node_type` tinyint NOT NULL COMMENT '1目标确认 2结果确认',
  `action_type` tinyint NOT NULL COMMENT '1人工确认 2自动确认 3终止',
  `operator_id` varchar(64) NULL DEFAULT NULL COMMENT '操作人ID，自动动作可为空',
  `operator_name` varchar(64) NULL DEFAULT NULL COMMENT '操作人名称',
  `operate_time` datetime NOT NULL COMMENT '操作时间',
  `remark` varchar(500) NULL DEFAULT NULL COMMENT '备注',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  KEY `idx_data_time` (`data_id`, `operate_time`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '流程记录';

-- ----------------------------
-- ep_emp_config_ref 员工配置钉版本（替代 8 张快照表的核心）
-- ----------------------------
CREATE TABLE `ep_emp_config_ref` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL COMMENT '数据ID',
  `config_type` tinyint NOT NULL COMMENT '1方案 2模板 3指标',
  `config_key` varchar(64) NOT NULL COMMENT '配置稳定标识，排查与反查用',
  `config_id` bigint NOT NULL COMMENT '锁定的版本行id，读取时按此 id 精确命中',
  `config_version` int NOT NULL COMMENT '版本号，仅用于展示与审计',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_data_type_key` (`data_id`, `config_type`, `config_key`),
  KEY `idx_config` (`config_type`, `config_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '员工配置版本引用';
-- ----------------------------
-- ep_emp_metric_result 员工指标得分（执行态，配置从版本表读）
-- ----------------------------
CREATE TABLE `ep_emp_metric_result` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL COMMENT '数据ID',
  `metric_id` bigint NOT NULL COMMENT '指标版本行id（ep_metric.id）',
  `sort_no` int NOT NULL COMMENT '展示排序，匹配时按模板顺序固化',
  `hit_score` decimal(10,2) NULL DEFAULT NULL COMMENT '命中规则得分；未出分为空',
  `hit_rule_seq` int NULL DEFAULT NULL COMMENT '命中的规则序号，1 优先级最高',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_data_metric` (`data_id`, `metric_id`),
  KEY `idx_data_sort` (`data_id`, `sort_no`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '员工指标得分';
-- ----------------------------
-- ep_emp_standard_state 员工转正标准达成状态（执行态）
-- ----------------------------
CREATE TABLE `ep_emp_standard_state` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL COMMENT '数据ID',
  `standard_id` bigint NOT NULL COMMENT '方案标准版本行id（ep_scheme_standard.id）',
  `achieve_status` tinyint NOT NULL DEFAULT 1 COMMENT '1待判定 2已达成 3未达成',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间，兼作最近判定时间',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_data_standard` (`data_id`, `standard_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '员工转正标准达成状态';
-- ============================================================
-- 四、日志与支撑
-- ============================================================

-- ----------------------------
-- ep_oper_log 通用操作日志
-- ----------------------------
CREATE TABLE `ep_oper_log` (
  `id` bigint NOT NULL COMMENT '数据id',
  `trace_id` varchar(64) NULL DEFAULT NULL COMMENT '链路ID',
  `service_name` varchar(64) NULL DEFAULT NULL COMMENT '服务名',
  `module` varchar(64) NULL DEFAULT NULL COMMENT '业务模块',
  `oper_type` varchar(32) NULL DEFAULT NULL COMMENT '操作类型',
  `method` varchar(255) NULL DEFAULT NULL COMMENT '方法签名',
  `request_uri` varchar(512) NULL DEFAULT NULL COMMENT '请求地址',
  `request_method` varchar(16) NULL DEFAULT NULL COMMENT 'HTTP 方法',
  `oper_param` mediumtext NULL COMMENT '请求参数',
  `json_result` mediumtext NULL COMMENT '返回结果',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1成功 0失败',
  `error_msg` varchar(2000) NULL DEFAULT NULL COMMENT '异常信息',
  `oper_id` varchar(64) NULL DEFAULT NULL COMMENT '操作人ID',
  `oper_name` varchar(64) NULL DEFAULT NULL COMMENT '操作人名称',
  `oper_ip` varchar(64) NULL DEFAULT NULL COMMENT '操作IP',
  `cost_ms` int NULL DEFAULT NULL COMMENT '耗时 ms',
  `oper_time` datetime NOT NULL COMMENT '操作时间',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  KEY `idx_oper_time` (`oper_time`),
  KEY `idx_oper` (`oper_id`, `oper_time`),
  KEY `idx_trace` (`trace_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '通用操作日志';

-- ----------------------------
-- ep_metric_adjust_log 考核数据调整日志
-- ----------------------------
CREATE TABLE `ep_metric_adjust_log` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL COMMENT '数据ID',
  `metric_code` varchar(64) NOT NULL COMMENT '考核数据编码',
  `metric_name` varchar(50) NULL DEFAULT NULL COMMENT '考核数据名称快照',
  `old_num_value` decimal(18,4) NULL DEFAULT NULL COMMENT '调整前数值',
  `old_text_value` varchar(128) NULL DEFAULT NULL COMMENT '调整前文本',
  `new_num_value` decimal(18,4) NULL DEFAULT NULL COMMENT '调整后数值',
  `new_text_value` varchar(128) NULL DEFAULT NULL COMMENT '调整后文本',
  `adjust_reason` varchar(500) NULL DEFAULT NULL COMMENT '调整原因',
  `operator_id` varchar(64) NULL DEFAULT NULL COMMENT '操作人ID',
  `operator_name` varchar(64) NULL DEFAULT NULL COMMENT '操作人名称',
  `adjust_time` datetime NOT NULL COMMENT '调整时间',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  KEY `idx_data_metric` (`data_id`, `metric_code`),
  KEY `idx_adjust_time` (`adjust_time`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '考核数据调整日志（保留≥1年）';

-- ----------------------------
-- ep_job_log 任务执行日志
-- ----------------------------
CREATE TABLE `ep_job_log` (
  `id` bigint NOT NULL COMMENT '数据id',
  `task_code` varchar(64) NOT NULL COMMENT '任务编码',
  `biz_date` date NOT NULL COMMENT '业务日期',
  `data_id` varchar(96) NOT NULL DEFAULT '' COMMENT '数据ID，批次级任务写空串',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1成功 2失败 3跳过',
  `fail_reason` varchar(500) NULL DEFAULT NULL COMMENT '失败原因',
  `cost_ms` int NULL DEFAULT NULL COMMENT '耗时 ms',
  `start_time` datetime NULL DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime NULL DEFAULT NULL COMMENT '结束时间',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task_date_data` (`task_code`, `biz_date`, `data_id`),
  KEY `idx_date_status` (`biz_date`, `status`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '任务执行日志';

-- ----------------------------
-- ep_notify_log 通知发送记录
-- ----------------------------
CREATE TABLE `ep_notify_log` (
  `id` bigint NOT NULL COMMENT '数据id',
  `data_id` varchar(96) NOT NULL DEFAULT '' COMMENT '数据ID，无关联员工时为空串',
  `notify_type` tinyint NOT NULL COMMENT '1催办 2预警 3祝贺信',
  `biz_date` date NOT NULL COMMENT '业务日期，用于催办按天去重',
  `receiver_id` varchar(64) NOT NULL DEFAULT '' COMMENT '接收人ID',
  `receiver_name` varchar(64) NULL DEFAULT NULL COMMENT '接收人名称',
  `channel` varchar(16) NOT NULL DEFAULT 'WECOM' COMMENT '渠道 WECOM/MAIL/SMS',
  `content` varchar(2000) NULL DEFAULT NULL COMMENT '发送内容',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1成功 0失败',
  `fail_reason` varchar(500) NULL DEFAULT NULL COMMENT '失败原因',
  `send_time` datetime NULL DEFAULT NULL COMMENT '发送时间',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_data_type_date_receiver` (`data_id`, `notify_type`, `biz_date`, `receiver_id`),
  KEY `idx_receiver_time` (`receiver_id`, `send_time`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '通知发送记录';

-- ----------------------------
-- ep_export_task 导出任务
-- ----------------------------
CREATE TABLE `ep_export_task` (
  `id` bigint NOT NULL COMMENT '数据id',
  `task_no` varchar(32) NOT NULL COMMENT '任务编号',
  `export_type` varchar(32) NOT NULL COMMENT '导出类型，如 EMPLOYEE_LIST/ASSESSMENT_DETAIL',
  `query_params` json NULL COMMENT '查询条件快照',
  `file_name` varchar(255) NULL DEFAULT NULL COMMENT '文件名',
  `file_url` varchar(512) NULL DEFAULT NULL COMMENT '文件地址（MinIO）',
  `file_size` bigint NULL DEFAULT NULL COMMENT '文件大小 字节',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1处理中 2成功 3失败',
  `fail_reason` varchar(500) NULL DEFAULT NULL COMMENT '失败原因',
  `operator_id` varchar(64) NULL DEFAULT NULL COMMENT '发起人ID',
  `operator_name` varchar(64) NULL DEFAULT NULL COMMENT '发起人名称',
  `finish_time` datetime NULL DEFAULT NULL COMMENT '完成时间',
  `expire_time` datetime NULL DEFAULT NULL COMMENT '文件过期时间',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '是否删除 0：否 1：是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task_no` (`task_no`),
  KEY `idx_operator` (`operator_id`, `create_time`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COMMENT = '导出任务';
