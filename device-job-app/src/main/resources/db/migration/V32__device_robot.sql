-- 机械手并入设备聚合：device 表增加机械手子实体列
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='device' AND COLUMN_NAME='robot_id');
SET @ddl := IF(@col = 0, 'ALTER TABLE `device` ADD COLUMN `robot_id` BIGINT DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='device' AND COLUMN_NAME='robot_status');
SET @ddl := IF(@col = 0, 'ALTER TABLE `device` ADD COLUMN `robot_status` VARCHAR(24) DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='device' AND COLUMN_NAME='robot_carrying_disc_id');
SET @ddl := IF(@col = 0, 'ALTER TABLE `device` ADD COLUMN `robot_carrying_disc_id` BIGINT DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='device' AND COLUMN_NAME='robot_target_type');
SET @ddl := IF(@col = 0, 'ALTER TABLE `device` ADD COLUMN `robot_target_type` VARCHAR(16) DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='device' AND COLUMN_NAME='robot_target_drive_id');
SET @ddl := IF(@col = 0, 'ALTER TABLE `device` ADD COLUMN `robot_target_drive_id` BIGINT DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='device' AND COLUMN_NAME='robot_target_column');
SET @ddl := IF(@col = 0, 'ALTER TABLE `device` ADD COLUMN `robot_target_column` INT DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='device' AND COLUMN_NAME='robot_target_layer');
SET @ddl := IF(@col = 0, 'ALTER TABLE `device` ADD COLUMN `robot_target_layer` INT DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='device' AND COLUMN_NAME='robot_target_slot');
SET @ddl := IF(@col = 0, 'ALTER TABLE `device` ADD COLUMN `robot_target_slot` INT DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='device' AND COLUMN_NAME='robot_target_disc_index');
SET @ddl := IF(@col = 0, 'ALTER TABLE `device` ADD COLUMN `robot_target_disc_index` INT DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;
