-- 文件区分单盘文件与跨盘文件，供回迁等流程选择不同业务分支。
ALTER TABLE `logical_disc_file`
    ADD COLUMN `disc_scope` VARCHAR(16) NOT NULL DEFAULT 'SINGLE_DISC'
        COMMENT '文件跨盘范围：SINGLE_DISC / CROSS_DISC' AFTER `file_path`;

UPDATE `logical_disc_file` f
SET f.`disc_scope` = (
    SELECT CASE
               WHEN COUNT(DISTINCT c.`logical_disc_id`) > 1 THEN 'CROSS_DISC'
               ELSE 'SINGLE_DISC'
           END
    FROM `logical_disc_file_chunk` c
    WHERE c.`logical_disc_file_id` = f.`id`
);
