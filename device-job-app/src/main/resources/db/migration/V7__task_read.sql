drop table if exists task_read;

create table task_read (
    id bigint not null comment '节点ID',
    task_group_id bigint not null comment '任务组ID，同组共享',
    parent_id bigint default null comment '父节点ID，根节点为null',
    task_name varchar(256) default null comment '节点名称',
    task_type varchar(50) default null comment '任务类型',
    step_code varchar(50) default null comment '步骤码：MOVE_IN/BURN/MIGRATE/MOVE_OUT/CLEAN',
    status varchar(20) default null comment '状态：PENDING/RUNNING/SUCCESS/FAILED',
    error_message varchar(500) default null comment '错误信息',
    device_id bigint default null comment '设备ID',
    disc_id bigint default null comment '光盘ID',
    drive_id bigint default null comment '光驱ID',
    level tinyint default 1 comment '层级：1=任务组 2=子任务',
    sort_order int default 0 comment '同级排序',
    create_time datetime default null comment '创建时间',
    update_time datetime default null comment '更新时间',
    primary key (id),
    key idx_group_id (task_group_id),
    key idx_parent_id (parent_id),
    key idx_group_step (task_group_id, step_code)
) engine=innodb default charset=utf8mb4 comment='任务读模型表（树形结构）';
