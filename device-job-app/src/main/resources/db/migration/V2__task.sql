CREATE TABLE `taskAggregate` (
                        `id` BIGINT NOT NULL COMMENT '任务ID',

                        `task_name` VARCHAR(128) DEFAULT NULL COMMENT '任务名称',
                        `task_description` VARCHAR(512) DEFAULT NULL COMMENT '任务描述',
                        `task_type` VARCHAR(64) DEFAULT NULL COMMENT '任务类型（burn/move/clean/check/...）',
                        `status` VARCHAR(32) DEFAULT NULL COMMENT '任务状态（created/scheduled/running/success/failed/...）',
                        `assigned_resource_id` BIGINT DEFAULT NULL COMMENT '分配的资源ID',

                        `result` TEXT DEFAULT NULL COMMENT '执行结果',
                        `error_message` TEXT DEFAULT NULL COMMENT '错误信息',
                        `error_code` VARCHAR(64) DEFAULT NULL COMMENT '错误码',

                        `retry_count` INT DEFAULT NULL COMMENT '已重试次数',
                        `max_retry_count` INT DEFAULT NULL COMMENT '最大重试次数',

                        `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
                        `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
                        `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
                        `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
                        `deleted` TINYINT DEFAULT NULL COMMENT '逻辑删除标识 0-未删除 1-已删除',

                        PRIMARY KEY (`id`),
                        KEY `idx_task_type` (`task_type`),
                        KEY `idx_status` (`status`),
                        KEY `idx_assigned_resource_id` (`assigned_resource_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务表';
