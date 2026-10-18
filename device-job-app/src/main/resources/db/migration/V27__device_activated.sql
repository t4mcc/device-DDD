-- device.activated: 未激活不能下发任务（Device 聚合不变式）
-- add device.activated only if it does not exist (idempotent)

SET @col_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'device'
      AND COLUMN_NAME = 'activated'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE `device` ADD COLUMN `activated` TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''whether device activated (inactive cannot dispatch tasks)''',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
