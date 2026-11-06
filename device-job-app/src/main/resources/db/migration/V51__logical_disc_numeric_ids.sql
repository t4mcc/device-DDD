-- 文件ID、文件块ID统一为 Long
ALTER TABLE `logical_disc_file`
    MODIFY COLUMN `file_id` BIGINT NOT NULL;

ALTER TABLE `logical_disc_file_chunk`
    MODIFY COLUMN `chunk_id` BIGINT NOT NULL;
