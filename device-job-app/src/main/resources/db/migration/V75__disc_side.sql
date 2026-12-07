-- 物理光盘增加朝上盘面；盘面容量/状态拆分到 disc_side
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'disc'
               AND COLUMN_NAME = 'face_up_side');
SET @ddl := IF(@col = 0,
               'ALTER TABLE `disc` ADD COLUMN `face_up_side` VARCHAR(2) NOT NULL DEFAULT ''A'' COMMENT ''当前朝上盘面 A/B''',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS `disc_side` (
    `id`              BIGINT      NOT NULL,
    `disc_id`         BIGINT      NOT NULL,
    `side`            VARCHAR(2)  NOT NULL,
    `capacity`        BIGINT      NOT NULL,
    `usable_capacity` BIGINT      NOT NULL,
    `used_capacity`   BIGINT      NOT NULL DEFAULT 0,
    `status`          VARCHAR(16) NOT NULL,
    `disabled`        TINYINT(1)  NOT NULL DEFAULT 0,
    `create_by`       VARCHAR(64) DEFAULT NULL,
    `create_time`     DATETIME    DEFAULT NULL,
    `update_by`       VARCHAR(64) DEFAULT NULL,
    `update_time`     DATETIME    DEFAULT NULL,
    `del_flag`        VARCHAR(1)  NOT NULL DEFAULT '0',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_disc_side` (`disc_id`, `side`),
    KEY `idx_disc_side_disc` (`disc_id`),
    KEY `idx_disc_side_status` (`status`, `disabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='光盘盘面';

-- 已有光盘回填为 A 面；型号未知或状态未知的盘面等待后续人工确认后补建
INSERT INTO `disc_side`
    (`id`, `disc_id`, `side`, `capacity`, `usable_capacity`, `used_capacity`,
     `status`, `disabled`, `create_time`, `update_time`, `del_flag`)
SELECT
    d.`id`,
    d.`id`,
    'A',
    CASE d.`model`
        WHEN 'CD_R' THEN 700000000
        WHEN 'DVD_R' THEN 4700000000
        WHEN 'DVD_R_DL' THEN 8500000000
        WHEN 'BD_R_25G' THEN 25000000000
        WHEN 'BD_R_50G' THEN 50000000000
        WHEN 'BD_R_100G' THEN 100000000000
        WHEN 'BD_R_200G' THEN 100000000000
        WHEN 'BD_RE_25G' THEN 25000000000
        WHEN 'BD_RE_50G' THEN 50000000000
    END,
    CASE d.`model`
        WHEN 'CD_R' THEN 660000000
        WHEN 'DVD_R' THEN 4400000000
        WHEN 'DVD_R_DL' THEN 8000000000
        WHEN 'BD_R_25G' THEN 22000000000
        WHEN 'BD_R_50G' THEN 45000000000
        WHEN 'BD_R_100G' THEN 90000000000
        WHEN 'BD_R_200G' THEN 90000000000
        WHEN 'BD_RE_25G' THEN 22000000000
        WHEN 'BD_RE_50G' THEN 45000000000
    END,
    LEAST(
        COALESCE(d.`used_capacity`, 0),
        CASE d.`model`
            WHEN 'CD_R' THEN 660000000
            WHEN 'DVD_R' THEN 4400000000
            WHEN 'DVD_R_DL' THEN 8000000000
            WHEN 'BD_R_25G' THEN 22000000000
            WHEN 'BD_R_50G' THEN 45000000000
            WHEN 'BD_R_100G' THEN 90000000000
            WHEN 'BD_R_200G' THEN 90000000000
            WHEN 'BD_RE_25G' THEN 22000000000
            WHEN 'BD_RE_50G' THEN 45000000000
        END
    ),
    CASE d.`status`
        WHEN 'BLANK' THEN 'UNUSED'
        WHEN 'UNFINALIZED' THEN 'WRITING'
        WHEN 'FINALIZED' THEN 'CLOSED'
        WHEN 'DAMAGED' THEN 'ABNORMAL'
        ELSE 'UNUSED'
    END,
    COALESCE(d.`disabled`, 0),
    COALESCE(d.`create_time`, NOW()),
    NOW(),
    '0'
FROM `disc` d
WHERE d.`model` IN ('CD_R', 'DVD_R', 'DVD_R_DL', 'BD_R_25G', 'BD_R_50G', 'BD_R_100G',
                    'BD_R_200G', 'BD_RE_25G', 'BD_RE_50G')
  AND d.`status` IS NOT NULL
  AND d.`status` <> 'UNKNOWN'
  AND NOT EXISTS (
      SELECT 1 FROM `disc_side` s WHERE s.`disc_id` = d.`id` AND s.`side` = 'A'
  );
