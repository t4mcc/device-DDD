-- 光驱属于 BURN 任务，不进入逻辑盘状态
ALTER TABLE `logical_disc` DROP COLUMN `drive_id`;
