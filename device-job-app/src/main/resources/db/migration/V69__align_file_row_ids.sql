-- 文件和文件块的持久化主键统一使用上层生成的领域 ID。
-- 先转为负数临时键，避免历史行主键与目标业务 ID 在更新过程中碰撞。

UPDATE `logical_disc_file_chunk` c
JOIN `logical_disc_file` f ON f.`id` = c.`logical_disc_file_id`
SET c.`logical_disc_file_id` = -c.`logical_disc_file_id`;

UPDATE `logical_disc_file`
SET `id` = -`id`;

UPDATE `logical_disc_file_chunk` c
JOIN `logical_disc_file` f ON f.`id` = c.`logical_disc_file_id`
SET c.`logical_disc_file_id` = f.`file_id`;

UPDATE `logical_disc_file`
SET `id` = `file_id`;

UPDATE `logical_disc_file_chunk`
SET `id` = -`id`;

UPDATE `logical_disc_file_chunk`
SET `id` = `chunk_id`;
