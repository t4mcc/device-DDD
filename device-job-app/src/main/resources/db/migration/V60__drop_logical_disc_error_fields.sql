-- 逻辑盘只保留业务字段；刻录错误属于任务/读模型，不再写入聚合表。
ALTER TABLE `logical_disc`
    DROP COLUMN `error_code`,
    DROP COLUMN `error_reason`;
