-- disc 位置类型化：归属盘匣 + 当前容器位置（替代坐标 + 多个可空字段）
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='disc' AND COLUMN_NAME='home_magazine_id');
SET @ddl := IF(@col = 0, 'ALTER TABLE `disc` ADD COLUMN `home_magazine_id` BIGINT DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='disc' AND COLUMN_NAME='home_slot_index');
SET @ddl := IF(@col = 0, 'ALTER TABLE `disc` ADD COLUMN `home_slot_index` INT DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='disc' AND COLUMN_NAME='current_type');
SET @ddl := IF(@col = 0, 'ALTER TABLE `disc` ADD COLUMN `current_type` VARCHAR(24) DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='disc' AND COLUMN_NAME='current_magazine_id');
SET @ddl := IF(@col = 0, 'ALTER TABLE `disc` ADD COLUMN `current_magazine_id` BIGINT DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='disc' AND COLUMN_NAME='current_slot_index');
SET @ddl := IF(@col = 0, 'ALTER TABLE `disc` ADD COLUMN `current_slot_index` INT DEFAULT NULL', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;
