-- 槽位占用由光盘当前位置表达，盘匣不再维护槽位映射
ALTER TABLE magazine DROP COLUMN slots;
