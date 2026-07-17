INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2230, 'APP内容池', 2000, 10, '#', '', 'M', '0', '1', '', 'fa fa-mobile', 'codex', sysdate(), 'APP端手机游戏和手机软件独立管理'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2230);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2231, 'APP分类', 2230, 1, '/gk/appCategory', '', 'C', '0', '1', 'gk:appCategory:view', 'fa fa-tags', 'codex', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2231);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2232, 'APP内容', 2230, 2, '/gk/appContent', '', 'C', '0', '1', 'gk:appContent:view', 'fa fa-android', 'codex', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2232);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2233, 'APP采集', 2230, 3, '/gk/appScrape', '', 'C', '0', '1', 'gk:appScrape:view', 'fa fa-cloud-download', 'codex', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2233);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2234, '采集记录', 2230, 4, '/gk/appScrape/tasks', '', 'C', '0', '1', 'gk:appScrape:view', 'fa fa-history', 'codex', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2234);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark) VALUES
(2240, 'APP分类查询', 2231, 1, '#', '', 'F', '0', '1', 'gk:appCategory:list', '#', 'codex', sysdate(), ''),
(2241, 'APP分类新增', 2231, 2, '#', '', 'F', '0', '1', 'gk:appCategory:add', '#', 'codex', sysdate(), ''),
(2242, 'APP分类修改', 2231, 3, '#', '', 'F', '0', '1', 'gk:appCategory:edit', '#', 'codex', sysdate(), ''),
(2243, 'APP分类删除', 2231, 4, '#', '', 'F', '0', '1', 'gk:appCategory:remove', '#', 'codex', sysdate(), ''),
(2250, 'APP内容查询', 2232, 1, '#', '', 'F', '0', '1', 'gk:appContent:list', '#', 'codex', sysdate(), ''),
(2251, 'APP内容新增', 2232, 2, '#', '', 'F', '0', '1', 'gk:appContent:add', '#', 'codex', sysdate(), ''),
(2252, 'APP内容修改', 2232, 3, '#', '', 'F', '0', '1', 'gk:appContent:edit', '#', 'codex', sysdate(), ''),
(2253, 'APP内容删除', 2232, 4, '#', '', 'F', '0', '1', 'gk:appContent:remove', '#', 'codex', sysdate(), ''),
(2260, 'APP采集预览', 2233, 1, '#', '', 'F', '0', '1', 'gk:appScrape:preview', '#', 'codex', sysdate(), ''),
(2261, 'APP采集导入', 2233, 2, '#', '', 'F', '0', '1', 'gk:appScrape:import', '#', 'codex', sysdate(), '')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), perms = VALUES(perms);
