-- FengPlus：商城祈愿配置、抽取记录与商品权重。
USE `fengplus`;

SET @column_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'fp_goods'
      AND COLUMN_NAME = 'draw_weight'
);
SET @ddl = IF(
    @column_exists = 0,
    'ALTER TABLE `fp_goods` ADD COLUMN `draw_weight` INT NOT NULL DEFAULT 1 COMMENT ''祈愿中奖权重，0 表示不参与'' AFTER `stock`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'fp_exchange_order'
      AND COLUMN_NAME = 'original_points_cost'
);
SET @ddl = IF(
    @column_exists = 0,
    'ALTER TABLE `fp_exchange_order` ADD COLUMN `original_points_cost` INT NULL DEFAULT NULL COMMENT ''商品原价，祈愿订单用于优惠展示'' AFTER `points_cost`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'fp_exchange_order'
      AND COLUMN_NAME = 'source'
);
SET @ddl = IF(
    @column_exists = 0,
    'ALTER TABLE `fp_exchange_order` ADD COLUMN `source` VARCHAR(16) NOT NULL DEFAULT ''EXCHANGE'' COMMENT ''EXCHANGE 普通兑换、GACHA 祈愿获得'' AFTER `original_points_cost`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'fp_exchange_order'
      AND COLUMN_NAME = 'gacha_draw_id'
);
SET @ddl = IF(
    @column_exists = 0,
    'ALTER TABLE `fp_exchange_order` ADD COLUMN `gacha_draw_id` BIGINT NULL DEFAULT NULL COMMENT ''关联祈愿记录'' AFTER `source`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @index_exists = (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'fp_exchange_order'
      AND INDEX_NAME = 'idx_fp_exchange_order_source'
);
SET @ddl = IF(
    @index_exists = 0,
    'ALTER TABLE `fp_exchange_order` ADD KEY `idx_fp_exchange_order_source` (`source`)',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @index_exists = (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'fp_exchange_order'
      AND INDEX_NAME = 'idx_fp_exchange_order_gacha_draw'
);
SET @ddl = IF(
    @index_exists = 0,
    'ALTER TABLE `fp_exchange_order` ADD KEY `idx_fp_exchange_order_gacha_draw` (`gacha_draw_id`)',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE `fp_exchange_order`
SET `original_points_cost` = `points_cost`
WHERE `original_points_cost` IS NULL
  AND (`source` = 'EXCHANGE' OR `source` IS NULL);

CREATE TABLE IF NOT EXISTS `fp_gacha_config` (
    `id` BIGINT NOT NULL,
    `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '1 开启，0 关闭',
    `draw_cost` INT NOT NULL DEFAULT 2 COMMENT '每次祈愿消耗小蜜蜂数量',
    `updated_by` BIGINT NULL DEFAULT NULL COMMENT '最后修改管理员',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO `fp_gacha_config` (`id`, `enabled`, `draw_cost`)
VALUES (1, 1, 2);

CREATE TABLE IF NOT EXISTS `fp_gacha_draw` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `request_id` VARCHAR(64) NOT NULL COMMENT '客户端幂等标识',
    `goods_id` BIGINT NOT NULL,
    `goods_name` VARCHAR(64) NOT NULL COMMENT '中奖时商品名称快照',
    `goods_image_url` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '中奖时商品图片快照',
    `goods_description` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '中奖时商品说明快照',
    `original_price` INT NOT NULL DEFAULT 0 COMMENT '中奖时商品原价',
    `points_cost` INT NOT NULL DEFAULT 0 COMMENT '本次实际消耗小蜜蜂数量',
    `draw_weight` INT NOT NULL DEFAULT 0 COMMENT '命中商品当时权重',
    `total_weight` BIGINT NOT NULL DEFAULT 0 COMMENT '当时有效奖池总权重',
    `probability_percent` DECIMAL(10,4) NOT NULL DEFAULT 0.0000 COMMENT '本次中奖概率（百分数）',
    `order_id` BIGINT NULL DEFAULT NULL COMMENT '关联兑换订单',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_fp_gacha_draw_user_request` (`user_id`, `request_id`),
    KEY `idx_fp_gacha_draw_user` (`user_id`, `id`),
    KEY `idx_fp_gacha_draw_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
