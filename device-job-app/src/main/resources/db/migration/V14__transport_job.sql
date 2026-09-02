CREATE TABLE transport_job (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_type       VARCHAR(64)   NOT NULL COMMENT '任务类型：MOVE_TO_DRIVE / RETURN_TO_SLOT / MOVE_TO_DRAWER / MOVE_TO_DRAWER_SIMPLE',
    status         VARCHAR(32)   NOT NULL COMMENT 'PENDING / EXECUTING / COMPLETED / FAILED / CANCELLED',
    disc_id        BIGINT        NOT NULL COMMENT '关联光盘 ID',
    source_type    VARCHAR(32)   NOT NULL COMMENT '源位置类型：DRIVE / SLOT / DRAWER',
    source_resource_id BIGINT   NOT NULL COMMENT '源位置资源 ID',
    target_type    VARCHAR(32)   NOT NULL COMMENT '目标位置类型：DRIVE / SLOT / DRAWER',
    target_resource_id BIGINT   NOT NULL COMMENT '目标位置资源 ID',
    retry_count    INT           NOT NULL DEFAULT 0 COMMENT '已重试次数',
    max_retries    INT           NOT NULL DEFAULT 3 COMMENT '最大重试次数',
    error_code     VARCHAR(64)   NULL COMMENT '错误码',
    error_message  VARCHAR(512)  NULL COMMENT '错误信息',
    create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_transport_job_status (status),
    INDEX idx_transport_job_disc (disc_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运输任务表';
