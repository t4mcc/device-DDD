CREATE TABLE `deviceResourceAggregate` (
                            `id` BIGINT NOT NULL COMMENT '资源ID',

                            `resource_code` VARCHAR(64) DEFAULT NULL COMMENT '资源编码',
                            `resource_type` VARCHAR(32) DEFAULT NULL COMMENT '资源类型（drive/robot/disc）',
                            `status` VARCHAR(32) DEFAULT NULL COMMENT '资源状态（idle/busy/offline）',
                            `current_task_id` BIGINT DEFAULT NULL COMMENT '当前占用的任务ID',

                            `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
                            `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
                            `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
                            `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
                            `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除标识 0-未删除 1-已删除',

                            PRIMARY KEY (`id`),
                            UNIQUE KEY `uk_resource_code` (`resource_code`),
                            KEY `idx_resource_type` (`resource_type`),
                            KEY `idx_status` (`status`),
                            KEY `idx_current_task_id` (`current_task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资源表';
