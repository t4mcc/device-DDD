-- Process Manager 流程实例（MOVE 迁移后使用；saga_state 继续服务旧 Saga）
CREATE TABLE IF NOT EXISTS `process_instance` (
    `process_id`           BIGINT       NOT NULL COMMENT '流程ID（当前等于taskId）',
    `definition_key`       VARCHAR(64)  NOT NULL COMMENT '流程定义，例如 MOVE',
    `current_state`        VARCHAR(64)  NOT NULL COMMENT '当前业务状态',
    `in_flight_action`     VARCHAR(64)  DEFAULT NULL COMMENT '执行中的动作；非空表示结果未知',
    `status`               VARCHAR(24)  NOT NULL COMMENT 'RUNNING/COMPENSATING/FAILED/MANUAL_REQUIRED/COMPLETED',
    `context_json`         TEXT         DEFAULT NULL COMMENT '业务上下文 JSON',
    `compensation_log_json` TEXT        DEFAULT NULL COMMENT '补偿日志 JSON（LIFO）',
    `retry_count`          INT          NOT NULL DEFAULT 0,
    `last_error`           VARCHAR(512) DEFAULT NULL,
    `update_time`          DATETIME     DEFAULT NULL,
    PRIMARY KEY (`process_id`),
    INDEX idx_process_status (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='process manager instance';
