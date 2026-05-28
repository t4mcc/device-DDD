ALTER TABLE `resource`
    ADD COLUMN `device_id` BIGINT DEFAULT NULL COMMENT 'Device id' AFTER `resource_code`,
    ADD COLUMN `device_code` VARCHAR(64) DEFAULT NULL COMMENT 'Device code' AFTER `device_id`,
    ADD COLUMN `metadata_json` JSON DEFAULT NULL COMMENT 'Device metadata' AFTER `current_task_id`;

ALTER TABLE `resource` DROP INDEX `uk_resource_code`;

ALTER TABLE `resource`
    ADD UNIQUE KEY `uk_device_resource` (`device_code`, `resource_type`, `resource_code`);
