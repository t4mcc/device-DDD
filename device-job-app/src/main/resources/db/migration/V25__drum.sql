-- Drum state merged into Device aggregate.
-- device.drum_status already created by V24; only add current_column (idempotent).
-- Keep an independent drum_view ledger.

DROP TABLE IF EXISTS `drum`;
DROP TABLE IF EXISTS `drum_view`;

-- add device.current_column only if it does not exist (idempotent)
SET @col_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'device'
      AND COLUMN_NAME = 'current_column'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE `device` ADD COLUMN `current_column` INT DEFAULT NULL COMMENT ''aligned column facing robot (0-based)''',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE `drum_view` (
    `id`             BIGINT      NOT NULL,
    `device_id`      BIGINT      DEFAULT NULL,
    `drum_status`    VARCHAR(32) DEFAULT NULL COMMENT 'ROTATING/LOCKED',
    `current_column` INT         DEFAULT NULL COMMENT 'aligned column facing robot (0-based)',
    `column_count`   INT         DEFAULT NULL COMMENT 'total columns',
    `update_time`    DATETIME    DEFAULT NULL,
    PRIMARY KEY (`id`),
    INDEX idx_dv_device_id (`device_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='drum ledger';
