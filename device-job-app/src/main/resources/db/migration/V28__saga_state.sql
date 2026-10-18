-- Saga 状态持久化（崩溃/重启恢复）
CREATE TABLE IF NOT EXISTS `saga_state` (
    `task_id`        BIGINT       NOT NULL,
    `task_type`      VARCHAR(32)  DEFAULT NULL,
    `device_id`      BIGINT       DEFAULT NULL,
    `robot_id`       BIGINT       DEFAULT NULL,
    `disc_id`        BIGINT       DEFAULT NULL,
    `drive_id`       BIGINT       DEFAULT NULL,
    `source_location` VARCHAR(64) DEFAULT NULL COMMENT 'column,layer,slot,discIndex',
    `target_location` VARCHAR(64) DEFAULT NULL COMMENT 'column,layer,slot,discIndex',
    `plan_kind`      VARCHAR(16)  DEFAULT NULL COMMENT 'LOAD/MOVE/RETURN',
    `plan_steps`     VARCHAR(512) DEFAULT NULL COMMENT 'comma separated MoveStep names',
    `next_step`      VARCHAR(32)  DEFAULT NULL,
    `in_flight_step` VARCHAR(32)  DEFAULT NULL COMMENT 'crash during action -> manual required',
    `transfer_step`  VARCHAR(32)  DEFAULT NULL,
    `status`         VARCHAR(24)  DEFAULT NULL,
    `retry_count`    INT          NOT NULL DEFAULT 0,
    `last_error`     VARCHAR(512) DEFAULT NULL,
    `update_time`    DATETIME     DEFAULT NULL,
    PRIMARY KEY (`task_id`),
    INDEX idx_saga_status (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='saga state (recovery)';
