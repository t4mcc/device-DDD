-- 作业策略：绑定设备，固定光盘型号，配置刻录/清理/回迁模式；策略与盘匣为多对多关系
CREATE TABLE `operation_strategy` (
    `id` BIGINT NOT NULL,
    `device_id` BIGINT NOT NULL,
    `disc_model` VARCHAR(64) NOT NULL,
    `burn_mode` VARCHAR(16) NOT NULL,
    `burn_cron` VARCHAR(64) DEFAULT NULL,
    `burn_next_run_at` DATETIME DEFAULT NULL,
    `clean_mode` VARCHAR(16) NOT NULL,
    `clean_cron` VARCHAR(64) DEFAULT NULL,
    `clean_next_run_at` DATETIME DEFAULT NULL,
    `migrate_return_mode` VARCHAR(16) NOT NULL,
    `create_time` DATETIME DEFAULT NULL,
    `update_time` DATETIME DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_strategy_burn_due` (`burn_next_run_at`),
    KEY `idx_strategy_clean_due` (`clean_next_run_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作业策略';

-- 策略与盘匣多对多绑定；一个盘匣可被多个策略绑定
CREATE TABLE `strategy_magazine_binding` (
    `strategy_id` BIGINT NOT NULL,
    `magazine_id` BIGINT NOT NULL,
    PRIMARY KEY (`strategy_id`, `magazine_id`),
    KEY `idx_binding_magazine` (`magazine_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='策略-盘匣绑定关系';

-- 逻辑盘快照策略
ALTER TABLE `logical_disc`
    ADD COLUMN `strategy_id` BIGINT DEFAULT NULL COMMENT '创建时策略ID' AFTER `id`,
    ADD COLUMN `device_id` BIGINT DEFAULT NULL COMMENT '策略快照：设备' AFTER `strategy_id`,
    ADD COLUMN `disc_model` VARCHAR(64) DEFAULT NULL COMMENT '策略快照：光盘型号' AFTER `device_id`,
    ADD COLUMN `burn_mode` VARCHAR(16) DEFAULT NULL COMMENT '策略快照：刻录模式' AFTER `disc_model`,
    ADD COLUMN `clean_mode` VARCHAR(16) DEFAULT NULL COMMENT '策略快照：清理模式' AFTER `burn_mode`,
    ADD COLUMN `migrate_return_mode` VARCHAR(16) DEFAULT NULL COMMENT '策略快照：回迁模式' AFTER `clean_mode`,
    ADD KEY `idx_logical_disc_strategy_status` (`strategy_id`, `status`);

-- 回迁还盘模式
ALTER TABLE `task`
    ADD COLUMN `migrate_return_mode` VARCHAR(16) DEFAULT NULL COMMENT '回迁还盘模式（仅 MIGRATE）' AFTER `file_ids`;

-- 文件清理请求幂等标记
ALTER TABLE `logical_disc_file`
    ADD COLUMN `cleanup_requested` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已发起异步清理请求' AFTER `archived`;
