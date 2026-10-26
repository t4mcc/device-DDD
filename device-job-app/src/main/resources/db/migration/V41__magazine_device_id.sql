-- 多设备：盘匣与盘匣台账归属设备
ALTER TABLE magazine ADD COLUMN device_id BIGINT NULL COMMENT '所属设备';
ALTER TABLE magazine_view ADD COLUMN device_id BIGINT NULL COMMENT '所属设备';

UPDATE magazine SET device_id = 1 WHERE device_id IS NULL;
UPDATE magazine_view SET device_id = 1 WHERE device_id IS NULL;

CREATE INDEX idx_magazine_device_id ON magazine (device_id);
CREATE INDEX idx_magazine_view_device_id ON magazine_view (device_id);
