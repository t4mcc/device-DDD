-- 流程参数收敛为单一 spec JSON
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'process'
               AND COLUMN_NAME = 'spec');
SET @ddl := IF(@col = 0,
               'ALTER TABLE `process` ADD COLUMN `spec` JSON DEFAULT NULL COMMENT ''流程参数 JSON''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE `process`
SET `spec` = JSON_OBJECT('type', 'BURN', 'discId', `disc_id`, 'driveId', `drive_id`,
                         'logicalDiscId', `logical_disc_id`)
WHERE `process_type` = 'BURN' AND `spec` IS NULL;

UPDATE `process`
SET `spec` = JSON_OBJECT('type', 'SCAN', 'discId', `disc_id`, 'driveId', `drive_id`)
WHERE `process_type` = 'SCAN' AND `spec` IS NULL;

UPDATE `process`
SET `spec` = JSON_OBJECT('type', 'MOVE', 'discId', `disc_id`, 'deviceId', `device_id`,
                         'sourceLocation', `source_location`, 'targetLocation', `target_location`)
WHERE `process_type` = 'MOVE' AND `spec` IS NULL;

UPDATE `process`
SET `spec` = JSON_OBJECT('type', 'FETCH', 'discId', `disc_id`, 'driveId', `drive_id`,
                         'logicalDiscId', `logical_disc_id`)
WHERE `process_type` = 'FETCH' AND `spec` IS NULL;

UPDATE `process`
SET `spec` = JSON_OBJECT('type', 'FLIP', 'discId', `disc_id`, 'side', `side`)
WHERE `process_type` = 'FLIP' AND `spec` IS NULL;
