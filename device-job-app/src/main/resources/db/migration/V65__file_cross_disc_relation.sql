-- 跨盘文件与逻辑盘的显式关系：普通文件不记录，跨盘文件每涉及一张逻辑盘记录一行。
CREATE TABLE `file_cross_disc` (
    `file_id` BIGINT NOT NULL COMMENT '文件ID',
    `logical_disc_id` BIGINT NOT NULL COMMENT '涉及的逻辑盘ID',
    PRIMARY KEY (`file_id`, `logical_disc_id`),
    KEY `idx_file_cross_disc_disc` (`logical_disc_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='跨盘文件-逻辑盘关系';

-- 回填历史跨盘文件关系
INSERT INTO `file_cross_disc` (`file_id`, `logical_disc_id`)
SELECT f.`file_id`, c.`logical_disc_id`
FROM `logical_disc_file` f
JOIN `logical_disc_file_chunk` c ON c.`logical_disc_file_id` = f.`id`
WHERE f.`cross_disc` = 1
GROUP BY f.`file_id`, c.`logical_disc_id`;

-- 跨盘状态改由关系表表达
ALTER TABLE `logical_disc_file`
    DROP COLUMN `cross_disc`;
