ALTER TABLE task
    DROP INDEX uk_task_request_id,
    DROP COLUMN request_id;
