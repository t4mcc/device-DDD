-- 转筒（可旋转盘桶）状态并入设备聚合：device 增加转筒列与状态；转筒台账独立保留
DROP TABLE IF EXISTS `drum`;
DROP TABLE IF EXISTS `drum_view`;

ALTER TABLE `device`
    ADD COLUMN `drum_status`    VARCHAR(32) DEFAULT NULL COMMENT '转筒状态: ROTATING/LOCKED',
    ADD COLUMN `current_column` INT         DEFAULT NULL COMMENT '当前对准机械手的列(0基)';

CREATE TABLE `drum_view` (
    `id`             BIGINT      NOT NULL,
    `device_id`      BIGINT      DEFAULT NULL,
    `drum_status`    VARCHAR(32) DEFAULT NULL COMMENT 'ROTATING/LOCKED',
    `current_column` INT         DEFAULT NULL COMMENT '当前对准机械手的列(0基)',
    `column_count`   INT         DEFAULT NULL COMMENT '总列数',
    `update_time`    DATETIME    DEFAULT NULL,
    PRIMARY KEY (`id`),
    INDEX idx_dv_device_id (`device_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='转筒台账';
