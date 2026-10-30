-- 转筒列号统一为 1 基；历史数据从 0 基迁移
UPDATE device SET current_column = current_column + 1 WHERE current_column IS NOT NULL;
UPDATE task SET target_column = target_column + 1 WHERE target_column IS NOT NULL;

ALTER TABLE device MODIFY COLUMN current_column INT DEFAULT NULL
    COMMENT 'aligned column facing robot (1-based)';
