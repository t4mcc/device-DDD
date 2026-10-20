-- disc 增加归属盘匣 id（入库时固化，归还目标）
SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'disc' AND COLUMN_NAME = 'magazine_id'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE `disc` ADD COLUMN `magazine_id` BIGINT DEFAULT NULL COMMENT ''home magazine (fixed at registration)''',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
