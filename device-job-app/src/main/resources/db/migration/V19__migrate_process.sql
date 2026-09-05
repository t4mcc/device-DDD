CREATE TABLE `migrate_process` (
    `id` BIGINT NOT NULL,
    `policy_id` BIGINT DEFAULT NULL COMMENT '策略ID',
    `current_step` VARCHAR(32) DEFAULT NULL COMMENT '当前步骤',
    `status` VARCHAR(32) DEFAULT NULL COMMENT '状态',
    `disc_id` BIGINT DEFAULT NULL COMMENT '光盘ID',
    `drive_id` BIGINT DEFAULT NULL COMMENT '光驱ID',
    `error_code` VARCHAR(64) DEFAULT NULL COMMENT '错误码',
    `error_reason` VARCHAR(256) DEFAULT NULL COMMENT '错误原因',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='回迁流程表';
