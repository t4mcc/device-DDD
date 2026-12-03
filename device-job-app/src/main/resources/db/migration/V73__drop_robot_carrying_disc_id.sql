-- 机械手不再维护携带光盘：位置由 Disc 权威维护
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'device'
               AND COLUMN_NAME = 'robot_carrying_disc_id');
SET @ddl := IF(@col > 0,
               'ALTER TABLE `device` DROP COLUMN `robot_carrying_disc_id`',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
