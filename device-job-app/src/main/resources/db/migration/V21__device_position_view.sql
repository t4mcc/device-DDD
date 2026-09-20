CREATE TABLE device_position_view (
    id            BIGINT       NOT NULL PRIMARY KEY,
    device_id     BIGINT       NULL     COMMENT '设备ID',
    drive_id      BIGINT       NOT NULL COMMENT '光驱ID',
    drive_code    VARCHAR(64)  NULL     COMMENT '光驱编号',
    old_status    VARCHAR(32)  NULL     COMMENT '旧状态',
    new_status    VARCHAR(32)  NULL     COMMENT '新状态',
    changed_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '变更时间',
    INDEX idx_device_position_view_device_id (device_id),
    INDEX idx_device_position_view_drive_id (drive_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备位置读模型视图';
