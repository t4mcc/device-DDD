-- ============================================
-- 适配前端 Geeker-Admin 的数据库更新脚本
-- 修改 sys_menu 表的 icon 和 url 为前端格式
-- ============================================

-- 1. 更新图标：Font Awesome → Element Plus
UPDATE sys_menu SET icon = 'HomeFilled'   WHERE icon = 'fa fa-home';
UPDATE sys_menu SET icon = 'Setting'      WHERE icon = 'fa fa-gear';
UPDATE sys_menu SET icon = 'Monitor'      WHERE icon = 'fa fa-video-camera';
UPDATE sys_menu SET icon = 'Menu'         WHERE icon = 'fa fa-bars';
UPDATE sys_menu SET icon = 'Position'     WHERE icon = 'fa fa-location-arrow';
UPDATE sys_menu SET icon = 'User'         WHERE icon = 'fa fa-user-o';
UPDATE sys_menu SET icon = 'Lock'         WHERE icon = 'fa fa-user-secret';
UPDATE sys_menu SET icon = 'Grid'         WHERE icon = 'fa fa-th-list';
UPDATE sys_menu SET icon = 'OfficeBuilding' WHERE icon = 'fa fa-outdent';
UPDATE sys_menu SET icon = 'Postcard'     WHERE icon = 'fa fa-address-card-o';
UPDATE sys_menu SET icon = 'CollectionTag' WHERE icon = 'fa fa-bookmark-o';
UPDATE sys_menu SET icon = 'Sunny'        WHERE icon = 'fa fa-sun-o';
UPDATE sys_menu SET icon = 'Bell'         WHERE icon = 'fa fa-bullhorn';
UPDATE sys_menu SET icon = 'EditPen'      WHERE icon = 'fa fa-pencil-square-o';
UPDATE sys_menu SET icon = 'UserFilled'   WHERE icon = 'fa fa-user-circle';
UPDATE sys_menu SET icon = 'List'         WHERE icon = 'fa fa-tasks';
UPDATE sys_menu SET icon = 'WarningFilled' WHERE icon = 'fa fa-bug';
UPDATE sys_menu SET icon = 'Box'          WHERE icon = 'fa fa-cube';
UPDATE sys_menu SET icon = 'Tickets'      WHERE icon = 'fa fa-wpforms';
UPDATE sys_menu SET icon = 'Document'     WHERE icon = 'fa fa-code';
UPDATE sys_menu SET icon = 'Link'         WHERE icon = 'fa fa-gg';
UPDATE sys_menu SET icon = 'Notebook'     WHERE icon = 'fa fa-address-book';
UPDATE sys_menu SET icon = 'Cpu'          WHERE icon = 'fa fa-dashboard';
UPDATE sys_menu SET icon = 'MagicStick'   WHERE icon = 'fa fa-file-code-o';
UPDATE sys_menu SET icon = 'Coin'         WHERE icon = 'fa fa-cny';

-- 2. 更新 url：把不必要的 # 去掉
UPDATE sys_menu SET url = '/system'        WHERE menu_id = 1;
UPDATE sys_menu SET url = '/monitor'       WHERE menu_id = 2;
UPDATE sys_menu SET url = '/tool'          WHERE menu_id = 3;
UPDATE sys_menu SET url = '/system/log'    WHERE menu_id = 108;

-- 3. 新增"首页"菜单（如果不存在）
INSERT IGNORE INTO sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (0, '首页', 0, '0', '/home', '', 'C', '0', '1', '', 'HomeFilled', 'admin', NOW(), '', NULL, '首页菜单');

-- 4. 给首页菜单分配权限给超级管理员角色
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 0);

-- 5. 新增设备管理菜单
INSERT IGNORE INTO sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (200, '设备管理', 0, '5', '/devices', '', 'C', '0', '1', 'device:manage', 'Cpu', 'admin', NOW(), '', NULL, '设备管理菜单');
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 200);
