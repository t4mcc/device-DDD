CREATE TABLE disc_location_view (
    id                BIGINT       NOT NULL PRIMARY KEY,
    disc_id           BIGINT       NOT NULL COMMENT '光盘ID',
    disc_code         VARCHAR(64)  NULL     COMMENT '光盘编号',
    device_id         BIGINT       NULL     COMMENT '设备ID',
    current_drive_id  BIGINT       NULL     COMMENT '当前所在光驱ID',
    location_type     VARCHAR(32)  NULL     COMMENT '位置类型: DRIVE/SLOT/DRAWER',
    location_id       BIGINT       NULL     COMMENT '位置资源ID',
    update_time       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_disc_location_view_disc_id (disc_id),
    INDEX idx_disc_location_view_device_id (device_id),
    INDEX idx_disc_location_view_drive_id (current_drive_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='光盘位置读模型视图';
