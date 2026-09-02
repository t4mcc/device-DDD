CREATE TABLE `process_record` (
    `id` BIGINT NOT NULL,
    `flow_id` BIGINT NOT NULL COMMENT '流程ID（burn_process.id 或 migrate.id）',
    `flow_type` VARCHAR(32) NOT NULL COMMENT '流程类型 BURN/MIGRATE',
    `step` VARCHAR(32) NOT NULL COMMENT '步骤名（RESERVED/MOVED/BURNED/RETURNED 等）',
    `step_status` VARCHAR(32) NOT NULL COMMENT '步骤状态 RUNNING/SUCCEEDED/FAILED',
    `command_name` VARCHAR(64) DEFAULT NULL COMMENT '命令名（MoveDiscCommand 等）',
    `command_status` VARCHAR(32) DEFAULT NULL COMMENT '命令状态 DISPATCHED/EXECUTED/FAILED',
    `command_params` JSON DEFAULT NULL COMMENT '命令内容（序列化JSON）',
    `error_code` VARCHAR(64) DEFAULT NULL COMMENT '错误码',
    `error_message` VARCHAR(256) DEFAULT NULL COMMENT '错误信息',
    `start_time` DATETIME DEFAULT NULL COMMENT '开始时间',
    `end_time` DATETIME DEFAULT NULL COMMENT '结束时间',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_flow_id` (`flow_id`),
    KEY `idx_flow_type` (`flow_type`),
    KEY `idx_step` (`step`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程记录表';
