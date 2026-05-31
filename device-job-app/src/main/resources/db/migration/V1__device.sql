CREATE TABLE `device` (
    `id` BIGINT NOT NULL,
    `device_code` VARCHAR(64) DEFAULT NULL COMMENT '设备编码',
    `device_name` VARCHAR(128) DEFAULT NULL COMMENT '设备名称',
    `host` VARCHAR(256) DEFAULT NULL COMMENT '主机地址',
    `port` INT DEFAULT NULL COMMENT '端口',
    `status` VARCHAR(32) DEFAULT NULL COMMENT '状态',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除 0-未删除 1-已删除',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备表';
