-- cross_disc 是文件主状态；file_cross_disc 是跨盘文件的冗余索引表，用于快速定位涉及的逻辑盘。
ALTER TABLE `logical_disc_file`
    ADD COLUMN `cross_disc` TINYINT(1) NOT NULL DEFAULT 0
        COMMENT '是否跨盘文件' AFTER `file_path`;

UPDATE `logical_disc_file` f
SET f.`cross_disc` = 1
WHERE EXISTS (
    SELECT 1
    FROM `file_cross_disc` c
    WHERE c.`file_id` = f.`file_id`
);
