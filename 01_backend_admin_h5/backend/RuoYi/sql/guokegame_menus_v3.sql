SET NAMES utf8mb4;

DELETE FROM sys_menu WHERE menu_id IN (2007, 2008) OR menu_id BETWEEN 2060 AND 2079;

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark) VALUES
(2007, '游戏版本', 2000, 7, '/gk/gameVersion', '', 'C', '0', '1', 'gk:gameVersion:view', 'fa fa-code-fork', 'codex', sysdate(), '游戏版本'),
(2008, '用户管理', 2000, 8, '/gk/userProfile', '', 'C', '0', '1', 'gk:userProfile:view', 'fa fa-users', 'codex', sysdate(), '用户管理'),
(2060, '版本查询', 2007, 1, '#', '', 'F', '0', '1', 'gk:gameVersion:list', '#', 'codex', sysdate(), ''),
(2061, '版本新增', 2007, 2, '#', '', 'F', '0', '1', 'gk:gameVersion:add', '#', 'codex', sysdate(), ''),
(2062, '版本修改', 2007, 3, '#', '', 'F', '0', '1', 'gk:gameVersion:edit', '#', 'codex', sysdate(), ''),
(2063, '版本删除', 2007, 4, '#', '', 'F', '0', '1', 'gk:gameVersion:remove', '#', 'codex', sysdate(), ''),
(2070, '用户查询', 2008, 1, '#', '', 'F', '0', '1', 'gk:userProfile:list', '#', 'codex', sysdate(), ''),
(2071, '用户新增', 2008, 2, '#', '', 'F', '0', '1', 'gk:userProfile:add', '#', 'codex', sysdate(), ''),
(2072, '用户修改', 2008, 3, '#', '', 'F', '0', '1', 'gk:userProfile:edit', '#', 'codex', sysdate(), ''),
(2073, '用户删除', 2008, 4, '#', '', 'F', '0', '1', 'gk:userProfile:remove', '#', 'codex', sysdate(), '');
