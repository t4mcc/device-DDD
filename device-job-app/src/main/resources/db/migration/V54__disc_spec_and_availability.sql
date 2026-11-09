-- 光盘业务规格与可用性：型号由人工登记，容量由型号推导；未登记型号的光盘默认 PENDING
ALTER TABLE `disc`
    ADD COLUMN `model` VARCHAR(64) DEFAULT NULL
        COMMENT '光盘型号（人工登记，容量由型号推导）' AFTER `disc_code`,
    ADD COLUMN `used_capacity` BIGINT NOT NULL DEFAULT 0
        COMMENT '已分配/已写入空间（字节）' AFTER `model`,
    ADD COLUMN `availability` VARCHAR(16) NOT NULL DEFAULT 'PENDING'
        COMMENT '业务可用性：PENDING/AVAILABLE/DISABLED' AFTER `status`,
    ADD KEY `idx_disc_availability` (`availability`);
