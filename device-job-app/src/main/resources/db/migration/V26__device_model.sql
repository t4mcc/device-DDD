-- Device model: PLC reports the model at registration; model determines the default layout.
-- Add device.model / device.drives idempotently (safe to re-run).

SET @col_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'device'
      AND COLUMN_NAME = 'model'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE `device` ADD COLUMN `model` VARCHAR(64) DEFAULT NULL COMMENT ''model code reported by PLC''',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'device'
      AND COLUMN_NAME = 'drives'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE `device` ADD COLUMN `drives` INT DEFAULT NULL COMMENT ''drive count from model layout''',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
