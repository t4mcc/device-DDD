-- 任务查询索引：支持状态/类型筛选与创建时间分页
SET @idx := (SELECT COUNT(*) FROM information_schema.STATISTICS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'task'
               AND INDEX_NAME = 'idx_task_status_time');
SET @ddl := IF(@idx = 0,
               'ALTER TABLE `task` ADD INDEX `idx_task_status_time` (`status`, `create_time`)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx := (SELECT COUNT(*) FROM information_schema.STATISTICS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'task'
               AND INDEX_NAME = 'idx_task_type_time');
SET @ddl := IF(@idx = 0,
               'ALTER TABLE `task` ADD INDEX `idx_task_type_time` (`task_type`, `create_time`)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx := (SELECT COUNT(*) FROM information_schema.STATISTICS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'task'
               AND INDEX_NAME = 'idx_task_create_time');
SET @ddl := IF(@idx = 0,
               'ALTER TABLE `task` ADD INDEX `idx_task_create_time` (`create_time`, `id`)',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
