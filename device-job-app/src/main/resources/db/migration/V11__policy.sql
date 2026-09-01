CREATE TABLE `policy` (
    `id` BIGINT NOT NULL,
    `return_after_migrate` TINYINT DEFAULT 0 COMMENT '回迁后是否还盘 0-不还盘 1-还盘',
    `disc_type` VARCHAR(32) DEFAULT NULL COMMENT '光盘类型 DVD/BLURAY/CD',
    `burn_mode` VARCHAR(32) DEFAULT NULL COMMENT '刻录模式 FULL/INCREMENTAL/QUICK',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='策略表';
