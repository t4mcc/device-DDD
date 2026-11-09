-- 底层设备分配的光盘序列号：与系统登记的业务编码 disc_code 区分
ALTER TABLE `disc`
    ADD COLUMN `serial_number` VARCHAR(128) DEFAULT NULL
        COMMENT '底层设备分配的光盘序列号' AFTER `disc_code`,
    ADD UNIQUE KEY `uk_disc_serial_number` (`serial_number`);
