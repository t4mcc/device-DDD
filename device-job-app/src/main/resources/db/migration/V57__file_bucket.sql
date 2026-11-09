-- 文件桶：外部 S3 / JuiceFS 桶。桶名唯一且创建后不可修改，桶不允许删除。
CREATE TABLE `file_bucket` (
    `id` BIGINT NOT NULL,
    `bucket_name` VARCHAR(128) NOT NULL,
    `create_time` DATETIME DEFAULT NULL,
    `update_time` DATETIME DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_file_bucket_name` (`bucket_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件桶';

-- 策略归属文件桶：桶与策略 1:1；历史策略允许 NULL，新策略创建时强制绑定。
ALTER TABLE `operation_strategy`
    ADD COLUMN `bucket_id` BIGINT DEFAULT NULL COMMENT '所属文件桶' AFTER `id`,
    ADD UNIQUE KEY `uk_strategy_bucket` (`bucket_id`);

-- 逻辑盘只保留 strategy_id，移除策略配置快照；容量仍在创建时由型号推导后固化。
ALTER TABLE `logical_disc`
    DROP COLUMN `device_id`,
    DROP COLUMN `disc_model`,
    DROP COLUMN `burn_mode`,
    DROP COLUMN `clean_mode`,
    DROP COLUMN `migrate_return_mode`;
