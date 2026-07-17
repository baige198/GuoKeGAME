SET NAMES utf8mb4;

DELETE FROM sys_menu WHERE menu_id = 2009 OR menu_id BETWEEN 2080 AND 2083;

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark) VALUES
(2009, '批量采集', 2000, 9, '/gk/batchScrape', '', 'C', '0', '1', 'gk:batchScrape:view', 'fa fa-cloud-download', 'codex', sysdate(), '批量采集'),
(2080, '批量采集查询', 2009, 1, '#', '', 'F', '0', '1', 'gk:batchScrape:view', '#', 'codex', sysdate(), ''),
(2081, '批量采集预览', 2009, 2, '#', '', 'F', '0', '1', 'gk:batchScrape:preview', '#', 'codex', sysdate(), ''),
(2082, '批量采集新增', 2009, 3, '#', '', 'F', '0', '1', 'gk:batchScrape:add', '#', 'codex', sysdate(), ''),
(2083, '批量采集处理', 2009, 4, '#', '', 'F', '0', '1', 'gk:batchScrape:process', '#', 'codex', sysdate(), '');
