-- 读侧直接查询写侧 PO，移除读模型视图
DROP TABLE IF EXISTS robot_arm_view;
DROP TABLE IF EXISTS drum_view;
DROP TABLE IF EXISTS magazine_view;
DROP TABLE IF EXISTS disc_location_view;
DROP TABLE IF EXISTS device_position_view;
DROP TABLE IF EXISTS task_status_view;

-- 告警改为写侧 PO 表
RENAME TABLE alarm_view TO alarm;
