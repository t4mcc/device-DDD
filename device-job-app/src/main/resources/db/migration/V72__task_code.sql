-- 对外展示任务编码
ALTER TABLE `task`
    ADD COLUMN `task_code` VARCHAR(64) DEFAULT NULL COMMENT '对外展示任务编码';

CREATE UNIQUE INDEX `uk_task_task_code` ON `task` (`task_code`);
