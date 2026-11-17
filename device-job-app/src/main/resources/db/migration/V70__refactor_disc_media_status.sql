-- 光盘状态只表达介质生命周期；物理位置由 current_* 字段独立表达。
-- 旧异常暂态需要人工确认位置，不能按旧 status 推断位置。
UPDATE `disc`
SET `current_type` = 'UNKNOWN',
    `current_magazine_id` = NULL,
    `current_slot_index` = NULL,
    `current_drive_id` = NULL
WHERE `status` = 'ABNORMAL';

-- 损坏优先，其次以已有写入量判断已封口；没有生命周期证据时保持待确认。
UPDATE `disc`
SET `status` = CASE
    WHEN `status` IN ('BROKEN', 'DAMAGED') THEN 'DAMAGED'
    WHEN `used_capacity` > 0 OR `status` = 'FINALIZED' THEN 'FINALIZED'
    WHEN `status` IN ('BLANK', 'UNFINALIZED') THEN `status`
    ELSE 'UNKNOWN'
END;

-- 禁用不能由介质状态、规格和位置推导，单独保留为布尔控制字段。
ALTER TABLE `disc`
    ADD COLUMN `disabled` TINYINT(1) NOT NULL DEFAULT 0
        COMMENT '是否被禁用' AFTER `status`;

UPDATE `disc`
SET `disabled` = (`availability` = 'DISABLED');

ALTER TABLE `disc`
    MODIFY COLUMN `status` VARCHAR(32) DEFAULT NULL
        COMMENT '介质生命周期：UNKNOWN/BLANK/UNFINALIZED/FINALIZED/DAMAGED',
    MODIFY COLUMN `current_type` VARCHAR(24) DEFAULT NULL
        COMMENT '当前位置：IN_MAGAZINE_SLOT/IN_DRIVE/CARRIED/UNKNOWN',
    DROP INDEX `idx_disc_availability`,
    DROP COLUMN `availability`;
