CREATE TABLE task_status_view (
    id            BIGINT       NOT NULL PRIMARY KEY,
    task_id       BIGINT       NOT NULL COMMENT '任务ID',
    task_type     VARCHAR(32)  NOT NULL COMMENT '任务类型: BURN/SCAN/MIGRATE',
    disc_id       BIGINT       NULL     COMMENT '光盘ID',
    drive_id      BIGINT       NULL     COMMENT '光驱ID',
    source_location VARCHAR(128) NULL  COMMENT '源位置',
    target_location VARCHAR(128) NULL  COMMENT '目标位置',
    status        VARCHAR(32)  NOT NULL COMMENT '任务状态: CREATED/PENDING/EXECUTING/COMPLETED/FAILED/CANCELLED',
    current_step  VARCHAR(32)  NULL     COMMENT '当前步骤: INIT/ALLOCATING/MOVING/BURNING/SCANNING/MIGRATING/RETURNING/COMPLETED',
    error_code    VARCHAR(64)  NULL     COMMENT '错误码',
    error_reason  VARCHAR(512) NULL     COMMENT '错误原因',
    retry_count   INT          NOT NULL DEFAULT 0 COMMENT '重试次数',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_task_status_view_task_id (task_id),
    INDEX idx_task_status_view_status (status),
    INDEX idx_task_status_view_task_type (task_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务状态读模型视图';
