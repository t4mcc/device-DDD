-- 文件块允许跨逻辑盘：块记录所属逻辑盘，文件行不再绑定单一逻辑盘。
-- 先补齐历史文件块的逻辑盘，再移除文件行上的逻辑盘和盘内顺序。
ALTER TABLE `logical_disc_file_chunk`
    ADD COLUMN `logical_disc_id` BIGINT DEFAULT NULL COMMENT '文件块所属逻辑盘' AFTER `logical_disc_file_id`;

UPDATE `logical_disc_file_chunk` c
JOIN `logical_disc_file` f ON f.`id` = c.`logical_disc_file_id`
SET c.`logical_disc_id` = f.`logical_disc_id`;

ALTER TABLE `logical_disc_file_chunk`
    MODIFY `logical_disc_id` BIGINT NOT NULL COMMENT '文件块所属逻辑盘',
    ADD KEY `idx_chunk_logical_disc` (`logical_disc_id`);

ALTER TABLE `logical_disc_file`
    DROP INDEX `idx_logical_disc_file_disc`,
    DROP COLUMN `logical_disc_id`,
    DROP COLUMN `sequence_no`;
