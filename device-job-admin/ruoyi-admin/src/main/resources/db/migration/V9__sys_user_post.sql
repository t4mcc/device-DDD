-- 用户与岗位关联表
drop table if exists sys_user_post;
create table sys_user_post (
  user_id   bigint(20) not null comment '用户ID',
  post_id   bigint(20) not null comment '岗位ID',
  primary key (user_id, post_id)
) engine=innodb comment = '用户与岗位关联表';

insert into sys_user_post values ('1', '1');
insert into sys_user_post values ('2', '2');
