-- 用户和角色关联表
drop table if exists sys_user_role;
create table sys_user_role (
  user_id   bigint(20) not null comment '用户ID',
  role_id   bigint(20) not null comment '角色ID',
  primary key(user_id, role_id)
) engine=innodb comment = '用户和角色关联表';

insert into sys_user_role values ('1', '1');
insert into sys_user_role values ('2', '2');
