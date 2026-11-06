-- 文件归档状态：online 表示对象存储在线副本，archived 表示已归档到光盘
ALTER TABLE `logical_disc_file`
    ADD COLUMN `online` TINYINT NOT NULL DEFAULT 1 COMMENT '对象存储在线副本' AFTER `sequence_no`,
    ADD COLUMN `archived` TINYINT NOT NULL DEFAULT 0 COMMENT '已归档到光盘' AFTER `online`;

-- 清理任务携带的目标文件ID列表（逗号分隔）
ALTER TABLE `task`
    ADD COLUMN `file_ids` VARCHAR(2048) DEFAULT NULL COMMENT '文件ID列表（仅清理任务）';
