-- 设备执行权由调度器按设备串行保证，不再持久化任务锁
ALTER TABLE device DROP COLUMN lock_owner_task_id;
