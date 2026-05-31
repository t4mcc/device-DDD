CREATE TABLE `domain_event` (
    `id` BIGINT NOT NULL,
    `event_type` VARCHAR(256) DEFAULT NULL COMMENT '事件类型',
    `event_data` TEXT COMMENT '事件数据JSON',
    `aggregate_id` VARCHAR(64) DEFAULT NULL COMMENT '聚合根ID',
    `aggregate_type` VARCHAR(128) DEFAULT NULL COMMENT '聚合根类型',
    `version` INT DEFAULT 0 COMMENT '事件版本',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除 0-未删除 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_aggregate_id` (`aggregate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='领域事件表';
