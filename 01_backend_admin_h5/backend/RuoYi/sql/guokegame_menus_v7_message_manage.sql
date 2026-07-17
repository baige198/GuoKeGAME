SET NAMES utf8mb4;

DELETE FROM sys_menu WHERE menu_id IN (2205, 2225);

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark) VALUES
(2205, '留言管理', 2200, 5, '/gk/messageManage', '', 'C', '0', '1', 'gk:messageManage:view', 'fa fa-comments', 'codex', sysdate(), 'H5 榜单留言与运营回复管理'),
(2225, '留言修改', 2205, 1, '#', '', 'F', '0', '1', 'gk:messageManage:edit', '#', 'codex', sysdate(), '');
