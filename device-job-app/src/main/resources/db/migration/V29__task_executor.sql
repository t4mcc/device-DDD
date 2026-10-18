-- task 携带执行设备/机械手（去掉 Saga 里的 demo 常量）
-- 幂等添加 task.device_id
SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'task' AND COLUMN_NAME = 'device_id'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE `task` ADD COLUMN `device_id` BIGINT DEFAULT NULL COMMENT ''executing device''',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 幂等添加 task.robot_id
SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'task' AND COLUMN_NAME = 'robot_id'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE `task` ADD COLUMN `robot_id` BIGINT DEFAULT NULL COMMENT ''executing robot arm''',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
