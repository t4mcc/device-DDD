-- 任务创建幂等键；为空表示不启用幂等
ALTER TABLE task ADD COLUMN request_id VARCHAR(128) NULL COMMENT '创建请求幂等键';
CREATE UNIQUE INDEX uk_task_request_id ON task (request_id);
