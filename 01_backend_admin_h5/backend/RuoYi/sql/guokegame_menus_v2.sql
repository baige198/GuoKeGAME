SET NAMES utf8mb4;

DELETE FROM sys_menu WHERE menu_id BETWEEN 2040 AND 2065;

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark) VALUES
(2005, '榜单管理', 2000, 5, '/gk/rankingBoard', '', 'C', '0', '1', 'gk:rankingBoard:view', 'fa fa-trophy', 'codex', sysdate(), '榜单管理'),
(2006, '客户端版本', 2000, 6, '/gk/clientVersion', '', 'C', '0', '1', 'gk:clientVersion:view', 'fa fa-mobile', 'codex', sysdate(), '客户端版本'),
(2040, '榜单查询', 2005, 1, '#', '', 'F', '0', '1', 'gk:rankingBoard:list', '#', 'codex', sysdate(), ''),
(2041, '榜单新增', 2005, 2, '#', '', 'F', '0', '1', 'gk:rankingBoard:add', '#', 'codex', sysdate(), ''),
(2042, '榜单修改', 2005, 3, '#', '', 'F', '0', '1', 'gk:rankingBoard:edit', '#', 'codex', sysdate(), ''),
(2043, '榜单删除', 2005, 4, '#', '', 'F', '0', '1', 'gk:rankingBoard:remove', '#', 'codex', sysdate(), ''),
(2050, '版本查询', 2006, 1, '#', '', 'F', '0', '1', 'gk:clientVersion:list', '#', 'codex', sysdate(), ''),
(2051, '版本新增', 2006, 2, '#', '', 'F', '0', '1', 'gk:clientVersion:add', '#', 'codex', sysdate(), ''),
(2052, '版本修改', 2006, 3, '#', '', 'F', '0', '1', 'gk:clientVersion:edit', '#', 'codex', sysdate(), ''),
(2053, '版本删除', 2006, 4, '#', '', 'F', '0', '1', 'gk:clientVersion:remove', '#', 'codex', sysdate(), '');
