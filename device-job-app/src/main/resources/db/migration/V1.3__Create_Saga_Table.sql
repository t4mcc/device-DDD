-- 创建 Saga 状态表
CREATE TABLE IF NOT EXISTS saga (
    id BIGINT PRIMARY KEY COMMENT 'Saga ID',
    task_id BIGINT COMMENT '关联的任务ID',
    type VARCHAR(50) NOT NULL COMMENT 'Saga类型：BURN_TASK, COPY_TASK等',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'Saga整体状态：PENDING, RUNNING, SUCCESS, FAILED',
    current_step VARCHAR(50) COMMENT '当前执行步骤：MOVE_DISC, BURN_DISC, RETURN_DISC',
    step_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '当前步骤状态：PENDING, RUNNING, SUCCESS, FAILED',
    retry_count INT DEFAULT 0 COMMENT '当前步骤重试次数',
    last_error TEXT COMMENT '最近一次错误信息',
    business_data JSON COMMENT '业务数据JSON（存储光盘ID、光驱ID等）',
    step_states JSON COMMENT '步骤执行状态JSON（记录各步骤完成情况）',
    create_by VARCHAR(50) DEFAULT 'system' COMMENT '创建人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(50) DEFAULT 'system' COMMENT '更新人',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除标识 0-未删除 1-已删除',
    
    INDEX idx_type_status (type, status),
    INDEX idx_task_id (task_id),
    INDEX idx_create_time (create_time),
    INDEX idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Saga状态表';