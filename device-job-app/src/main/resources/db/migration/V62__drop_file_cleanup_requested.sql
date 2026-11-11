-- 文件聚合不再维护清理请求标记；清理幂等由请求 ID 和上层文件系统保证。
ALTER TABLE `logical_disc_file`
    DROP COLUMN `cleanup_requested`;
