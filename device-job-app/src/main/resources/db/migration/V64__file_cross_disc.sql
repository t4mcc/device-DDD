-- 文件跨盘状态改为布尔值：true = 跨盘文件，false = 单盘文件。
ALTER TABLE `logical_disc_file`
    ADD COLUMN `cross_disc` TINYINT(1) NOT NULL DEFAULT 0
        COMMENT '是否跨盘文件' AFTER `file_path`;

UPDATE `logical_disc_file`
SET `cross_disc` = CASE WHEN `disc_scope` = 'CROSS_DISC' THEN 1 ELSE 0 END;

ALTER TABLE `logical_disc_file`
    DROP COLUMN `disc_scope`;
