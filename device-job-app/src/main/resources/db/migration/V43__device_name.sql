-- 设备名称属于展示信息，不进入设备聚合；直接存写侧 PO
ALTER TABLE device ADD COLUMN device_name VARCHAR(128) NULL COMMENT '设备名称（展示用）';
