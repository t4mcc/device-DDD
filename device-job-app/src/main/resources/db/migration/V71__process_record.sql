-- 统一流程表：Burn/Scan/Move/Fetch/Flip 共用
CREATE TABLE `process_record` (
    `id` BIGINT NOT NULL,
    `task_id` BIGINT NOT NULL,
    `process_type` VARCHAR(32) NOT NULL,
    `status` VARCHAR(32) NOT NULL,
    `disc_id` BIGINT DEFAULT NULL,
    `drive_id` BIGINT DEFAULT NULL,
    `logical_disc_id` BIGINT DEFAULT NULL,
    `device_id` BIGINT DEFAULT NULL,
    `source_location` VARCHAR(128) DEFAULT NULL,
    `target_location` VARCHAR(128) DEFAULT NULL,
    `side` VARCHAR(32) DEFAULT NULL,
    `attempt_count` INT NOT NULL DEFAULT 0,
    `create_time` DATETIME DEFAULT NULL,
    `update_time` DATETIME DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_process_record_task` (`task_id`),
    KEY `idx_process_record_type_status` (`process_type`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一流程表';
