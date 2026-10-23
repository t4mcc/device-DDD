-- 拆分独立 PM 后，旧 TRANSFER 定义不再由任何 PM 推进；运行中的实例转人工处理
UPDATE `process_instance`
SET `status` = 'MANUAL_REQUIRED',
    `last_error` = 'TRANSFER definition retired; manual handling required'
WHERE `definition_key` = 'TRANSFER'
  AND `status` = 'RUNNING';
