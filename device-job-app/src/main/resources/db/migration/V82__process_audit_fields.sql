-- 流程表统一审计字段，与 BasePO 对齐
ALTER TABLE `process`
    ADD COLUMN `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    ADD COLUMN `update_by` VARCHAR(64) DEFAULT NULL COMMENT '修改人',
    ADD COLUMN `del_flag` VARCHAR(1) NOT NULL DEFAULT '0' COMMENT '删除标记';
