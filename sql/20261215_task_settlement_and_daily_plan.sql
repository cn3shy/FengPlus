USE `fengplus`;

SET @column_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'fp_task'
      AND COLUMN_NAME = 'rule_config'
);
SET @ddl = IF(
    @column_exists = 0,
    'ALTER TABLE `fp_task` ADD COLUMN `rule_config` VARCHAR(2000) NOT NULL DEFAULT '''' COMMENT ''扩展规则 JSON，例如每日预算与剩余金额条件'' AFTER `meal_rule`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'fp_task'
      AND COLUMN_NAME = 'settlement_mode'
);
SET @ddl = IF(
    @column_exists = 0,
    'ALTER TABLE `fp_task` ADD COLUMN `settlement_mode` VARCHAR(24) NOT NULL DEFAULT ''ON_SUBMIT'' COMMENT ''ON_SUBMIT 提交制、DAILY_SETTLEMENT 每日结算制'' AFTER `rule_config`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'fp_task'
      AND COLUMN_NAME = 'settlement_start_date'
);
SET @ddl = IF(
    @column_exists = 0,
    'ALTER TABLE `fp_task` ADD COLUMN `settlement_start_date` DATE NULL DEFAULT NULL COMMENT ''每日结算规则生效日期'' AFTER `settlement_mode`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'fp_task'
      AND COLUMN_NAME = 'allow_backfill'
);
SET @ddl = IF(
    @column_exists = 0,
    'ALTER TABLE `fp_task` ADD COLUMN `allow_backfill` TINYINT NOT NULL DEFAULT 1 COMMENT ''补录记录是否计入任务：1 是，0 否'' AFTER `settlement_start_date`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

ALTER TABLE `fp_task`
    MODIFY COLUMN `trigger_type` VARCHAR(24) NOT NULL COMMENT 'RECORD_MEAL、THREE_MEALS、STREAK_DAYS、MEAL_COMBO、DAILY_PLAN';
