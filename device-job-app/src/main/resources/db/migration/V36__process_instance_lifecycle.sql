-- Process Manager 长流程生命周期字段
ALTER TABLE `process_instance`
    ADD COLUMN `last_progress_at` DATETIME     DEFAULT NULL COMMENT '最近一次进展时间',
    ADD COLUMN `deadline`         DATETIME     DEFAULT NULL COMMENT '流程截止时间',
    ADD COLUMN `max_retries`      INT          NOT NULL DEFAULT 0 COMMENT '最大重试次数',
    ADD COLUMN `cancel_requested` TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否已请求取消';
