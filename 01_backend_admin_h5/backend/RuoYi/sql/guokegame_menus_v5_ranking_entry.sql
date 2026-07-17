SET NAMES utf8mb4;

DELETE FROM sys_menu WHERE menu_id = 2084 AND perms = 'gk:rankingEntry:remove';

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2090, '榜单条目', 2005, 5, '/gk/rankingEntry', '', 'C', '0', '1', 'gk:rankingEntry:view', 'fa fa-list-ol', 'codex', sysdate(), '榜单条目管理'
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2090);

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2091, '条目查询', 2090, 1, '#', '', 'F', '0', '1', 'gk:rankingEntry:list', '#', 'codex', sysdate(), ''
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2091);

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2092, '条目新增', 2090, 2, '#', '', 'F', '0', '1', 'gk:rankingEntry:add', '#', 'codex', sysdate(), ''
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2092);

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2093, '条目修改', 2090, 3, '#', '', 'F', '0', '1', 'gk:rankingEntry:edit', '#', 'codex', sysdate(), ''
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2093);

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2094, '条目删除', 2090, 4, '#', '', 'F', '0', '1', 'gk:rankingEntry:remove', '#', 'codex', sysdate(), ''
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2094);
