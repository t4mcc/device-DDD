-- 逻辑盘不再持有刻录任务ID：Task 通过 logicalDiscId 单向引用逻辑盘，
-- 避免逻辑盘与 BURN 任务形成双向聚合引用。
ALTER TABLE `logical_disc`
    DROP INDEX `idx_logical_disc_burn_task`,
    DROP COLUMN `burn_task_id`;
