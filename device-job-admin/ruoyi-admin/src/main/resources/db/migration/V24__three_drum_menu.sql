-- 滚筒光盘库 3D 模拟器菜单
-- 添加到 sys_menu 表，作为设备管理(200)的子菜单
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (204, '滚筒光盘库', 200, 3, '/device/three-drum/index', '', 'C', '0', '1', 'device:3d-drum:view', 'VideoCamera', 'admin', sysdate(), '', null, '滚筒光盘库3D模拟器菜单');

-- 授予超级管理员(role_id=1)该菜单权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 204);

-- 授予普通角色(role_id=2)该菜单权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (2, 204);
