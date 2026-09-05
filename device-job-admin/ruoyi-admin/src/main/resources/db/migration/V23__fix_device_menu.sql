-- 修复设备管理菜单结构
-- 将 menu_id=200 改为目录类型(M)，并添加设备管理页面子菜单

-- 1. 将设备管理从 type='C' 改为 type='M'（目录）
UPDATE sys_menu SET menu_type = 'M', url = '#' WHERE menu_id = 200;

-- 2. 添加设备管理页面子菜单（作为目录下的第一个子菜单）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (203, '设备管理', 200, 1, '/device/index', '', 'C', '0', '1', 'device:manage:view', 'Cpu', 'admin', sysdate(), '', null, '设备管理页面菜单');

-- 3. 授予超级管理员(role_id=1)该菜单权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 203);

-- 4. 授予普通角色(role_id=2)该菜单权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (2, 203);

-- 5. 更新3D刻录机的显示顺序，确保在设备管理页面之后
UPDATE sys_menu SET order_num = 2 WHERE menu_id = 202;
