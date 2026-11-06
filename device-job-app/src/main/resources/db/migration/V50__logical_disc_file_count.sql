-- 逻辑盘文件数：聚合只维护计数，不把文件清单载入内存
ALTER TABLE `logical_disc`
    ADD COLUMN `file_count` INT NOT NULL DEFAULT 0 COMMENT '已装入文件数' AFTER `used_bytes`;

UPDATE `logical_disc` d
SET d.`file_count` = (SELECT COUNT(*) FROM `logical_disc_file` f WHERE f.`logical_disc_id` = d.`id`);
