-- FengPlus 数据库初始化脚本
-- 使用有权限的账号（一般是 root）执行一次：mysql -u root -p < init.sql
-- 脚本可重复执行，已存在的对象会被跳过；脚本不包含 COMMIT。

CREATE DATABASE IF NOT EXISTS `fengplus`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- 业务账号，请与 .env 里的 DB_USER / DB_PASSWORD 保持一致
CREATE USER IF NOT EXISTS 'fengplus'@'%' IDENTIFIED BY 'change-me';
CREATE USER IF NOT EXISTS 'fengplus'@'localhost' IDENTIFIED BY 'change-me';
GRANT ALL PRIVILEGES ON `fengplus`.* TO 'fengplus'@'%';
GRANT ALL PRIVILEGES ON `fengplus`.* TO 'fengplus'@'localhost';
FLUSH PRIVILEGES;

USE `fengplus`;

CREATE TABLE IF NOT EXISTS `fp_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `shyid_sub` VARCHAR(64) NOT NULL,
    `username` VARCHAR(64) NOT NULL DEFAULT '',
    `nickname` VARCHAR(64) NOT NULL DEFAULT '',
    `avatar_url` VARCHAR(512) NULL DEFAULT NULL,
    `email` VARCHAR(128) NULL DEFAULT NULL,
    `shyid_roles` VARCHAR(255) NOT NULL DEFAULT 'USER' COMMENT 'ShyID 应用内身份，逗号分隔',
    `is_admin` TINYINT NOT NULL DEFAULT 0 COMMENT '兼容旧字段；来自 shyid_roles',
    `status` VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE 正常，DISABLED 禁用',
    `streak_days` INT NOT NULL DEFAULT 0 COMMENT '连续记录天数',
    `last_record_date` DATE NULL DEFAULT NULL COMMENT '最近一次有记录的日期',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_fp_user_shyid_sub` (`shyid_sub`),
    KEY `idx_fp_user_username` (`username`),
    KEY `idx_fp_user_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `fp_file` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `original_name` VARCHAR(255) NOT NULL DEFAULT '',
    `stored_path` VARCHAR(255) NOT NULL,
    `content_type` VARCHAR(128) NOT NULL DEFAULT '',
    `size_bytes` BIGINT NOT NULL DEFAULT 0,
    `is_public` TINYINT NOT NULL DEFAULT 0 COMMENT '1 公开（如商品图片）',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_fp_file_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `fp_meal` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `meal_date` DATE NOT NULL,
    `meal_type` VARCHAR(16) NOT NULL COMMENT 'BREAKFAST、LUNCH、DINNER、SNACK',
    `meal_time` DATETIME NULL DEFAULT NULL,
    `total_calorie` INT NOT NULL DEFAULT 0 COMMENT '总热量（千卡）',
    `total_cost` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '总金额（元）',
    `remark` VARCHAR(255) NOT NULL DEFAULT '',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_fp_meal_user_date` (`user_id`, `meal_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `fp_meal_item` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `meal_id` BIGINT NOT NULL,
    `name` VARCHAR(64) NOT NULL,
    `portion` VARCHAR(64) NOT NULL DEFAULT '',
    `calorie` INT NOT NULL DEFAULT 0,
    `price` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    PRIMARY KEY (`id`),
    KEY `idx_fp_meal_item_meal` (`meal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `fp_meal_image` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `meal_id` BIGINT NOT NULL,
    `file_id` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_fp_meal_image_meal` (`meal_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `fp_task` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(64) NOT NULL,
    `trigger_type` VARCHAR(24) NOT NULL COMMENT 'RECORD_MEAL、THREE_MEALS、STREAK_DAYS、MEAL_COMBO、DAILY_PLAN',
    `meal_type` VARCHAR(16) NOT NULL DEFAULT '' COMMENT '限定用餐类型，空表示不限',
    `meal_rule` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '餐次组合规则，例如 BREAKFAST=FORBIDDEN,LUNCH=REQUIRED,DINNER=FORBIDDEN,SNACK=OPTIONAL',
    `rule_config` VARCHAR(2000) NOT NULL DEFAULT '' COMMENT '扩展规则 JSON，例如每日预算与剩余金额条件',
    `settlement_mode` VARCHAR(24) NOT NULL DEFAULT 'ON_SUBMIT' COMMENT 'ON_SUBMIT 提交制、DAILY_SETTLEMENT 每日结算制',
    `settlement_start_date` DATE NULL DEFAULT NULL COMMENT '每日结算规则生效日期',
    `allow_backfill` TINYINT NOT NULL DEFAULT 1 COMMENT '补录记录是否计入任务：1 是，0 否',
    `target_value` INT NOT NULL DEFAULT 0 COMMENT '目标数值，例如 7 天',
    `reward` INT NOT NULL DEFAULT 0 COMMENT '奖励小蜜蜂数量',
    `repeat_type` VARCHAR(24) NOT NULL COMMENT 'DAILY_REPEAT、DAILY_ONCE、ONCE、REPEATABLE',
    `status` VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE、DISABLED',
    `sort_no` INT NOT NULL DEFAULT 0,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `fp_user_task` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `task_id` BIGINT NOT NULL,
    `period_key` VARCHAR(64) NOT NULL COMMENT '完成周期标识',
    `reward` INT NOT NULL DEFAULT 0 COMMENT '本次发放的小蜜蜂数量',
    `completed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_fp_user_task_period` (`user_id`, `task_id`, `period_key`),
    KEY `idx_fp_user_task_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `fp_points_account` (
    `user_id` BIGINT NOT NULL,
    `balance` INT NOT NULL DEFAULT 0 COMMENT '当前余额',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `fp_points_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `change_value` INT NOT NULL COMMENT '变动数量，正数为获得，负数为消费',
    `balance_after` INT NOT NULL COMMENT '变动后的余额',
    `biz_type` VARCHAR(24) NOT NULL COMMENT 'TASK、EXCHANGE、EXCHANGE_REFUND、ADMIN_ADJUST',
    `biz_id` BIGINT NULL DEFAULT NULL COMMENT '关联的业务编号',
    `remark` VARCHAR(128) NOT NULL DEFAULT '',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_fp_points_log_user` (`user_id`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `fp_goods` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(64) NOT NULL,
    `description` VARCHAR(512) NOT NULL DEFAULT '',
    `image_url` VARCHAR(512) NOT NULL DEFAULT '',
    `price` INT NOT NULL DEFAULT 0 COMMENT '所需小蜜蜂数量',
    `stock` INT NOT NULL DEFAULT -1 COMMENT '库存，-1 表示不限',
    `status` VARCHAR(16) NOT NULL DEFAULT 'ON_SHELF' COMMENT 'ON_SHELF、OFF_SHELF',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `fp_exchange_order` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `order_no` VARCHAR(32) NOT NULL,
    `user_id` BIGINT NOT NULL,
    `goods_id` BIGINT NOT NULL,
    `points_cost` INT NOT NULL DEFAULT 0 COMMENT '消耗的小蜜蜂数量',
    `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING、DELIVERED、CANCELLED',
    `remark` VARCHAR(255) NOT NULL DEFAULT '',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_fp_exchange_order_no` (`order_no`),
    KEY `idx_fp_exchange_order_user` (`user_id`),
    KEY `idx_fp_exchange_order_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `fp_ai_usage` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `model` VARCHAR(64) NOT NULL DEFAULT '',
    `prompt_tokens` INT NOT NULL DEFAULT 0,
    `completion_tokens` INT NOT NULL DEFAULT 0,
    `total_tokens` INT NOT NULL DEFAULT 0,
    `success` TINYINT NOT NULL DEFAULT 0 COMMENT '1 成功，0 失败',
    `error_message` VARCHAR(500) NULL DEFAULT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_fp_ai_usage_user` (`user_id`),
    KEY `idx_fp_ai_usage_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
