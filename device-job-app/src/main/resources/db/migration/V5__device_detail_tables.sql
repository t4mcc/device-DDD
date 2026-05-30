CREATE TABLE `device` (
    `id` BIGINT NOT NULL COMMENT '设备ID',
    `device_code` VARCHAR(64) DEFAULT NULL COMMENT '设备编码',
    `device_name` VARCHAR(128) DEFAULT NULL COMMENT '设备名称',
    `host` VARCHAR(128) DEFAULT NULL COMMENT '主机地址',
    `port` INT DEFAULT NULL COMMENT '端口号',
    `status` VARCHAR(32) DEFAULT NULL COMMENT '设备状态',
    `create_by` VARCHAR(64) DEFAULT NULL,
    `create_time` DATETIME DEFAULT NULL,
    `update_by` VARCHAR(64) DEFAULT NULL,
    `update_time` DATETIME DEFAULT NULL,
    `deleted` TINYINT DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_device_code` (`device_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备表';

CREATE TABLE `drive` (
    `id` BIGINT NOT NULL COMMENT '光驱ID',
    `device_id` BIGINT NOT NULL COMMENT '所属设备ID',
    `drive_code` VARCHAR(64) NOT NULL COMMENT '光驱编码',
    `drive_name` VARCHAR(128) DEFAULT NULL COMMENT '光驱名称',
    `status` VARCHAR(32) DEFAULT NULL COMMENT '状态',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_drive_device_code` (`device_id`, `drive_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='光驱表';

CREATE TABLE `magazine` (
    `id` BIGINT NOT NULL COMMENT '盘匣ID',
    `device_id` BIGINT NOT NULL COMMENT '所属设备ID',
    `magazine_code` VARCHAR(64) NOT NULL COMMENT '盘匣编码',
    `magazine_name` VARCHAR(128) DEFAULT NULL COMMENT '盘匣名称',
    `status` VARCHAR(32) DEFAULT NULL COMMENT '状态',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_magazine_device_code` (`device_id`, `magazine_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘匣表';

CREATE TABLE `disc` (
    `id` BIGINT NOT NULL COMMENT '光盘ID',
    `device_id` BIGINT NOT NULL COMMENT '所属设备ID',
    `magazine_id` BIGINT DEFAULT NULL COMMENT '所属盘匣ID',
    `disc_no` VARCHAR(32) DEFAULT NULL COMMENT '光盘编号',
    `disc_type` VARCHAR(32) DEFAULT NULL COMMENT '光盘类型(DVD/Blu-ray/CD)',
    `capacity` VARCHAR(64) DEFAULT NULL COMMENT '容量',
    `writable` TINYINT DEFAULT 1 COMMENT '是否可写 0-只读 1-可写',
    `status` VARCHAR(32) DEFAULT NULL COMMENT '状态',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_disc_device_id` (`device_id`),
    KEY `idx_disc_magazine_id` (`magazine_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='光盘表';
