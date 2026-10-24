ALTER TABLE `task`
    ADD COLUMN `magazine_id` BIGINT NULL COMMENT '目标盘匣ID' AFTER `device_id`;
