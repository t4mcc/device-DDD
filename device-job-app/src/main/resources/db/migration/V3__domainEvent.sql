-- 领域事件表
CREATE TABLE IF NOT EXISTS `domain_event` (
                                              `id` bigint NOT NULL COMMENT '事件ID',
                                              `event_type` varchar(200) NOT NULL COMMENT '事件类型',
    `event_data` longtext NOT NULL COMMENT '事件数据(JSON格式)',
    `aggregate_id` varchar(100) DEFAULT NULL COMMENT '聚合根ID',
    `aggregate_type` varchar(100) DEFAULT NULL COMMENT '聚合根类型',
    `version` int DEFAULT 1 COMMENT '事件版本',
    `create_by` varchar(100) DEFAULT 'system' COMMENT '创建人',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(100) DEFAULT 'system' COMMENT '更新人',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` tinyint DEFAULT NULL COMMENT '逻辑删除标识 0-未删除 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_event_type` (`event_type`),
    KEY `idx_aggregate` (`aggregate_type`, `aggregate_id`),
    KEY `idx_create_time` (`create_time`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='领域事件表';
