-- 任务参数收敛为单一 spec JSON
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'task'
               AND COLUMN_NAME = 'spec');
SET @ddl := IF(@col = 0,
               'ALTER TABLE `task` ADD COLUMN `spec` JSON DEFAULT NULL COMMENT ''任务参数 JSON''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'BURN', 'discId', `disc_id`, 'driveId', `drive_id`,
                         'logicalDiscId', `logical_disc_id`)
WHERE `task_type` = 'BURN' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'SCAN', 'discId', `disc_id`, 'driveId', `drive_id`)
WHERE `task_type` = 'SCAN' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'MIGRATE', 'discId', `disc_id`, 'driveId', `drive_id`,
                         'logicalDiscId', `logical_disc_id`, 'returnMode', `migrate_return_mode`)
WHERE `task_type` = 'MIGRATE' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'MOVE', 'discId', `disc_id`, 'driveId', `drive_id`)
WHERE `task_type` = 'MOVE' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'OPEN_MAGAZINE', 'magazineId', `magazine_id`)
WHERE `task_type` = 'OPEN_MAGAZINE' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'CLOSE_MAGAZINE', 'magazineId', `magazine_id`)
WHERE `task_type` = 'CLOSE_MAGAZINE' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'PICK_DISC', 'discId', `disc_id`)
WHERE `task_type` = 'PICK_DISC' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'PLACE_DISC', 'discId', `disc_id`, 'driveId', `drive_id`,
                         'targetColumn', `target_column`, 'targetLayer', `target_layer`,
                         'targetMagazineSlot', `target_slot`, 'targetDiscSlot', `target_disc_index`)
WHERE `task_type` = 'PLACE_DISC' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'EJECT_TRAY', 'driveId', `drive_id`)
WHERE `task_type` = 'EJECT_TRAY' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'RETRACT_TRAY', 'driveId', `drive_id`)
WHERE `task_type` = 'RETRACT_TRAY' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'ROTATE_DRUM', 'targetColumn', `target_column`)
WHERE `task_type` = 'ROTATE_DRUM' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'HOME_DRUM')
WHERE `task_type` = 'HOME_DRUM' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'MOVE_ROBOT_ARM', 'targetLayer', `target_layer`, 'targetSlot', `target_slot`)
WHERE `task_type` = 'MOVE_ROBOT_ARM' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'HOME_ROBOT_ARM')
WHERE `task_type` = 'HOME_ROBOT_ARM' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'CLEAR_ROBOT_FAULT')
WHERE `task_type` = 'CLEAR_ROBOT_FAULT' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'CLEAR_DRIVE_FAULT', 'driveId', `drive_id`)
WHERE `task_type` = 'CLEAR_DRIVE_FAULT' AND `spec` IS NULL;

UPDATE `task`
SET `spec` = JSON_OBJECT('type', 'CLEAN', 'fileIds', `file_ids`)
WHERE `task_type` = 'CLEAN' AND `spec` IS NULL;
