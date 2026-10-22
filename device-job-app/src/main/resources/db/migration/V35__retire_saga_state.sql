-- saga_state 已由 process_instance 取代：把遗留 RUNNING 行标记人工，停止自动恢复
UPDATE `saga_state`
SET `status` = 'MANUAL_REQUIRED',
    `last_error` = 'saga_state retired; use process_instance',
    `update_time` = NOW()
WHERE `status` = 'RUNNING';
