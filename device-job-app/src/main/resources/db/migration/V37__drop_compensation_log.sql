-- 移除逆序补偿：流程实例不再持久化补偿日志
ALTER TABLE `process_instance`
    DROP COLUMN `compensation_log_json`;
