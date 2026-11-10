-- 逻辑盘状态收敛为 OPEN / SEALED / COMPLETED。
-- 历史状态映射：FULL、BURNING、BURN_FAILED -> SEALED；BURNED -> COMPLETED。
UPDATE `logical_disc`
SET `status` = 'SEALED'
WHERE `status` IN ('FULL', 'BURNING', 'BURN_FAILED');

UPDATE `logical_disc`
SET `status` = 'COMPLETED'
WHERE `status` = 'BURNED';
