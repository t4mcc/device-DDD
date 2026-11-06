-- 文件块在逻辑盘中的起始地址：顺序追加 + 64KB 对齐
ALTER TABLE `logical_disc_file_chunk`
    ADD COLUMN `allocated_size` BIGINT NOT NULL DEFAULT 0
        COMMENT '逻辑盘实际占用空间（字节，64KB 对齐）' AFTER `chunk_path`,
    ADD COLUMN `logical_offset` BIGINT NOT NULL DEFAULT 0
        COMMENT '逻辑盘起始地址' AFTER `allocated_size`;

-- 回填历史数据：blockSize 向上对齐为 allocatedSize，再按逻辑盘内顺序累加 logicalOffset
CREATE TEMPORARY TABLE `tmp_file_block_offset` AS
SELECT c.`id` AS `block_row_id`,
       (c.`chunk_size` + 65535) DIV 65536 * 65536 AS `allocated_size`,
       SUM((c.`chunk_size` + 65535) DIV 65536 * 65536) OVER (
           PARTITION BY f.`logical_disc_id`
           ORDER BY f.`sequence_no`, f.`id`, c.`sequence_no`, c.`id`
           ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
       ) - ((c.`chunk_size` + 65535) DIV 65536 * 65536) AS `logical_offset`
FROM `logical_disc_file_chunk` c
JOIN `logical_disc_file` f ON f.`id` = c.`logical_disc_file_id`;

UPDATE `logical_disc_file_chunk` c
JOIN `tmp_file_block_offset` t ON t.`block_row_id` = c.`id`
SET c.`allocated_size` = t.`allocated_size`,
    c.`logical_offset` = t.`logical_offset`;

DROP TEMPORARY TABLE `tmp_file_block_offset`;

-- used_bytes 同步为对齐后的已分配地址空间
UPDATE `logical_disc` d
LEFT JOIN (
    SELECT f.`logical_disc_id`,
           SUM(c.`allocated_size`) AS `used_bytes`
    FROM `logical_disc_file` f
    JOIN `logical_disc_file_chunk` c ON c.`logical_disc_file_id` = f.`id`
    GROUP BY f.`logical_disc_id`
) u ON u.`logical_disc_id` = d.`id`
SET d.`used_bytes` = COALESCE(u.`used_bytes`, 0);
