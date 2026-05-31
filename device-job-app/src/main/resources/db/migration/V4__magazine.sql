CREATE TABLE `magazine` (
    `id` BIGINT NOT NULL,
    `device_id` BIGINT DEFAULT NULL COMMENT '所属设备ID',
    `magazine_code` VARCHAR(64) DEFAULT NULL COMMENT '盘匣编码',
    `magazine_name` VARCHAR(128) DEFAULT NULL COMMENT '盘匣名称',
    `status` VARCHAR(32) DEFAULT NULL COMMENT '状态',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除 0-未删除 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_device_id` (`device_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘匣表';
