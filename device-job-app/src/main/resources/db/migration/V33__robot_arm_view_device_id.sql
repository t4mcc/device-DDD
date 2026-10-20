-- robot_arm_view 改按 deviceId 标识（一设备一机械手）
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='robot_arm_view' AND COLUMN_NAME='device_id');
SET @ddl := IF(@col = 0, 'ALTER TABLE `robot_arm_view` ADD COLUMN `device_id` BIGINT DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

UPDATE `robot_arm_view` SET `device_id` = `robot_id` WHERE `device_id` IS NULL AND `robot_id` IS NOT NULL;
