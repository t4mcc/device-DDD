-- 事件风暴重构：核心表与读模型表结构对齐（全新部署，直接重建）
DROP TABLE IF EXISTS `device`;
DROP TABLE IF EXISTS `robot`;
DROP TABLE IF EXISTS `robot_arm`;
DROP TABLE IF EXISTS `magazine`;
DROP TABLE IF EXISTS `drive`;
DROP TABLE IF EXISTS `disc`;
DROP TABLE IF EXISTS `task`;
DROP TABLE IF EXISTS `task_read`;
DROP TABLE IF EXISTS `policy`;
DROP TABLE IF EXISTS `process_record`;
DROP TABLE IF EXISTS `transport_job`;
DROP TABLE IF EXISTS `scan`;
DROP TABLE IF EXISTS `migrate_process`;
DROP TABLE IF EXISTS `domain_event`;
DROP TABLE IF EXISTS `task_status_view`;
DROP TABLE IF EXISTS `device_position_view`;
DROP TABLE IF EXISTS `robot_arm_view`;
DROP TABLE IF EXISTS `magazine_view`;
DROP TABLE IF EXISTS `disc_location_view`;
DROP TABLE IF EXISTS `alarm_view`;

CREATE TABLE `device` (
    `id`                  BIGINT       NOT NULL,
    `ip`                  VARCHAR(64)  DEFAULT NULL,
    `port`                INT          DEFAULT NULL,
    `status`              VARCHAR(32)  DEFAULT NULL COMMENT 'ONLINE/OFFLINE/ERROR',
    `drum_status`         VARCHAR(32)  DEFAULT NULL COMMENT 'ROTATING/LOCKED',
    `lock_owner_task_id`  BIGINT       DEFAULT NULL COMMENT '设备执行权持有任务',
    `columns`             INT          DEFAULT NULL,
    `layers`              INT          DEFAULT NULL,
    `magazines`           INT          DEFAULT NULL,
    `slots_per_magazine`  INT          DEFAULT NULL,
    `create_time`         DATETIME     DEFAULT NULL,
    `update_time`         DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='滚筒设备';

CREATE TABLE `robot_arm` (
    `id`               BIGINT      NOT NULL,
    `status`           VARCHAR(32) DEFAULT NULL COMMENT 'IDLE/MOVING/PICKING/PLACING/CARRYING/FAULT',
    `carrying_disc_id` BIGINT      DEFAULT NULL,
    `z_position`       INT         DEFAULT NULL,
    `update_time`      DATETIME    DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='机械手';

CREATE TABLE `magazine` (
    `id`          BIGINT      NOT NULL,
    `column_no`   INT         DEFAULT NULL,
    `layer_no`    INT         DEFAULT NULL,
    `magazine_no` INT         DEFAULT NULL,
    `open_state`  VARCHAR(32) DEFAULT NULL COMMENT 'CLOSED/OPEN',
    `slots`       VARCHAR(2048) DEFAULT NULL COMMENT '槽位占用 slotIndex:discId,...',
    `update_time` DATETIME    DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘匣';

CREATE TABLE `drive` (
    `id`              BIGINT      NOT NULL,
    `device_id`       BIGINT      DEFAULT NULL,
    `status`          VARCHAR(32) DEFAULT NULL COMMENT 'IDLE/BUSY/FAULT/OFFLINE',
    `current_disc_id` BIGINT      DEFAULT NULL,
    `tray_state`      VARCHAR(32) DEFAULT NULL COMMENT 'RETRACTED/EJECTED',
    `update_time`     DATETIME    DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='光驱';

CREATE TABLE `disc` (
    `id`              BIGINT       NOT NULL,
    `disc_code`       VARCHAR(128) DEFAULT NULL,
    `home_column`     INT          DEFAULT NULL,
    `home_layer`      INT          DEFAULT NULL,
    `home_slot`       INT          DEFAULT NULL,
    `home_disc_index` INT          DEFAULT NULL,
    `status`          VARCHAR(32)  DEFAULT NULL COMMENT 'IN_LIBRARY/CARRIED/IN_DRIVE/ABNORMAL/OUT_LIBRARY/BROKEN',
    `cur_column`      INT          DEFAULT NULL,
    `cur_layer`       INT          DEFAULT NULL,
    `cur_slot`        INT          DEFAULT NULL,
    `cur_disc_index`  INT          DEFAULT NULL,
    `current_drive_id` BIGINT      DEFAULT NULL,
    `device_id`       BIGINT       DEFAULT NULL,
    `update_time`     DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='光盘';

CREATE TABLE `task` (
    `id`                BIGINT      NOT NULL,
    `task_type`         VARCHAR(32) DEFAULT NULL COMMENT 'BURN/SCAN/MIGRATE/MOVE',
    `disc_id`           BIGINT      DEFAULT NULL,
    `drive_id`          BIGINT      DEFAULT NULL,
    `target_column`     INT         DEFAULT NULL,
    `target_layer`      INT         DEFAULT NULL,
    `target_slot`       INT         DEFAULT NULL,
    `target_disc_index` INT         DEFAULT NULL,
    `status`            VARCHAR(32) DEFAULT NULL COMMENT 'RUNNING/SUCCESS/FAILED/CANCELLED',
    `error_code`        VARCHAR(64) DEFAULT NULL,
    `error_reason`      VARCHAR(512) DEFAULT NULL,
    `create_time`       DATETIME    DEFAULT NULL,
    `update_time`       DATETIME    DEFAULT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务单';

CREATE TABLE `task_status_view` (
    `id`              BIGINT       NOT NULL,
    `task_id`         BIGINT       NOT NULL,
    `task_type`       VARCHAR(32)  DEFAULT NULL,
    `disc_id`         BIGINT       DEFAULT NULL,
    `drive_id`        BIGINT       DEFAULT NULL,
    `business_source` VARCHAR(128) DEFAULT NULL,
    `status`          VARCHAR(32)  DEFAULT NULL,
    `current_step`    VARCHAR(32)  DEFAULT NULL COMMENT 'PREPARE/LOAD/EXECUTE/RETURN/CLOSED',
    `result`          VARCHAR(512) DEFAULT NULL,
    `robot_actions`   VARCHAR(1024) DEFAULT NULL,
    `create_time`     DATETIME     DEFAULT NULL,
    `update_time`     DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`),
    INDEX idx_tsv_task_id (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务台账';

CREATE TABLE `device_position_view` (
    `id`              BIGINT      NOT NULL,
    `device_id`       BIGINT      DEFAULT NULL,
    `drive_id`        BIGINT      DEFAULT NULL,
    `status`          VARCHAR(32) DEFAULT NULL,
    `current_disc_id` BIGINT      DEFAULT NULL,
    `tray_state`      VARCHAR(32) DEFAULT NULL,
    `update_time`     DATETIME    DEFAULT NULL,
    PRIMARY KEY (`id`),
    INDEX idx_dpv_drive_id (`drive_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='光驱台账';

CREATE TABLE `robot_arm_view` (
    `id`               BIGINT      NOT NULL,
    `robot_id`         BIGINT      DEFAULT NULL,
    `status`           VARCHAR(32) DEFAULT NULL,
    `carrying_disc_id` BIGINT      DEFAULT NULL,
    `z_position`       INT         DEFAULT NULL,
    `update_time`      DATETIME    DEFAULT NULL,
    PRIMARY KEY (`id`),
    INDEX idx_rav_robot_id (`robot_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='机械手台账';

CREATE TABLE `magazine_view` (
    `id`          BIGINT      NOT NULL,
    `magazine_id` BIGINT      DEFAULT NULL,
    `column_no`   INT         DEFAULT NULL,
    `layer_no`    INT         DEFAULT NULL,
    `open_state`  VARCHAR(32) DEFAULT NULL,
    `slots`       VARCHAR(2048) DEFAULT NULL,
    `update_time` DATETIME    DEFAULT NULL,
    PRIMARY KEY (`id`),
    INDEX idx_mv_magazine_id (`magazine_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘匣台账';

CREATE TABLE `disc_location_view` (
    `id`               BIGINT       NOT NULL,
    `disc_id`          BIGINT       DEFAULT NULL,
    `disc_code`        VARCHAR(128) DEFAULT NULL,
    `status`           VARCHAR(32)  DEFAULT NULL,
    `device_id`        BIGINT       DEFAULT NULL,
    `current_location` VARCHAR(128) DEFAULT NULL,
    `current_drive_id` BIGINT       DEFAULT NULL,
    `update_time`      DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`),
    INDEX idx_dlv_disc_id (`disc_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='光盘台账';

CREATE TABLE `alarm_view` (
    `id`            BIGINT       NOT NULL,
    `alarm_type`    VARCHAR(64)  DEFAULT NULL,
    `task_id`       BIGINT       DEFAULT NULL,
    `task_type`     VARCHAR(32)  DEFAULT NULL,
    `device_id`     BIGINT       DEFAULT NULL,
    `error_code`    VARCHAR(64)  DEFAULT NULL,
    `error_message` VARCHAR(512) DEFAULT NULL,
    `raised_time`   DATETIME     DEFAULT NULL,
    `acknowledged`  TINYINT      DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警视图';
