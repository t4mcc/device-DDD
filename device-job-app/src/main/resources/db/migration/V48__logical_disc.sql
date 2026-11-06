-- 逻辑盘：文件先按逻辑容量聚合，满盘后绑定一张物理光盘并创建刻录任务
CREATE TABLE `logical_disc` (
    `id` BIGINT NOT NULL,
    `capacity_bytes` BIGINT NOT NULL COMMENT '逻辑容量（字节）',
    `used_bytes` BIGINT NOT NULL DEFAULT 0 COMMENT '已用容量（字节）',
    `status` VARCHAR(32) NOT NULL COMMENT 'OPEN/FULL/BURNING/BURNED/BURN_FAILED',
    `disc_id` BIGINT DEFAULT NULL COMMENT '绑定的物理光盘',
    `drive_id` BIGINT DEFAULT NULL COMMENT '刻录光驱',
    `burn_task_id` BIGINT DEFAULT NULL COMMENT 'BURN 任务ID',
    `error_code` VARCHAR(64) DEFAULT NULL,
    `error_reason` VARCHAR(512) DEFAULT NULL,
    `create_time` DATETIME DEFAULT NULL,
    `update_time` DATETIME DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_logical_disc_disc_id` (`disc_id`),
    KEY `idx_logical_disc_status` (`status`),
    KEY `idx_logical_disc_burn_task` (`burn_task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='逻辑盘';

CREATE TABLE `logical_disc_file` (
    `id` BIGINT NOT NULL,
    `logical_disc_id` BIGINT NOT NULL,
    `file_id` VARCHAR(128) NOT NULL,
    `file_size` BIGINT NOT NULL,
    `file_path` VARCHAR(1024) NOT NULL,
    `sequence_no` INT NOT NULL,
    `create_time` DATETIME DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_logical_disc_file_file_id` (`file_id`),
    KEY `idx_logical_disc_file_disc` (`logical_disc_id`, `sequence_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='逻辑盘文件清单';

CREATE TABLE `logical_disc_file_chunk` (
    `id` BIGINT NOT NULL,
    `logical_disc_file_id` BIGINT NOT NULL,
    `chunk_id` VARCHAR(128) NOT NULL,
    `chunk_size` BIGINT NOT NULL,
    `chunk_path` VARCHAR(1024) NOT NULL,
    `sequence_no` INT NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_logical_disc_chunk` (`logical_disc_file_id`, `chunk_id`),
    KEY `idx_logical_disc_chunk_file` (`logical_disc_file_id`, `sequence_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='逻辑盘文件块清单';

ALTER TABLE `task`
    ADD COLUMN `logical_disc_id` BIGINT DEFAULT NULL COMMENT '逻辑盘ID（仅自动逻辑盘刻录）',
    ADD KEY `idx_task_logical_disc_id` (`logical_disc_id`);
