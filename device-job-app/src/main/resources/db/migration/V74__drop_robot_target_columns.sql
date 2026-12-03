-- 机械手不持久化业务目标位置：目标随命令/流程传递，由流程记录权威保存
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'device'
               AND COLUMN_NAME = 'robot_target_type');
SET @ddl := IF(@col > 0,
               'ALTER TABLE `device`
                  DROP COLUMN `robot_target_type`,
                  DROP COLUMN `robot_target_drive_id`,
                  DROP COLUMN `robot_target_column`,
                  DROP COLUMN `robot_target_layer`,
                  DROP COLUMN `robot_target_slot`,
                  DROP COLUMN `robot_target_disc_index`',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
