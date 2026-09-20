CREATE TABLE alarm_view (
    id            BIGINT       NOT NULL PRIMARY KEY,
    alarm_type    VARCHAR(64)  NOT NULL COMMENT '告警类型: TASK_FAILED/TASK_TIMEOUT/DEVICE_ERROR等',
    task_id       BIGINT       NULL     COMMENT '关联任务ID',
    task_type     VARCHAR(32)  NULL     COMMENT '任务类型: BURN/SCAN/MIGRATE',
    device_id     BIGINT       NULL     COMMENT '关联设备ID',
    error_code    VARCHAR(64)  NULL     COMMENT '错误码',
    error_message VARCHAR(1024) NULL    COMMENT '错误信息',
    raised_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '告警时间',
    acknowledged  TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否已确认: 0-否 1-是',
    INDEX idx_alarm_view_task_id (task_id),
    INDEX idx_alarm_view_alarm_type (alarm_type),
    INDEX idx_alarm_view_acknowledged (acknowledged)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警读模型视图';
