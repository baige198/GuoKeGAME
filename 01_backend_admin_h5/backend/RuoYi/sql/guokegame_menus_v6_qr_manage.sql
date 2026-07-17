SET NAMES utf8mb4;

DELETE FROM sys_menu WHERE menu_id IN (2204, 2224);

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark) VALUES
(2204, '二维码管理', 2200, 4, '/gk/qrManage', '', 'C', '0', '1', 'gk:qrManage:view', 'fa fa-qrcode', 'codex', sysdate(), 'H5 底部栏二维码配置'),
(2224, '二维码修改', 2204, 1, '#', '', 'F', '0', '1', 'gk:qrManage:edit', '#', 'codex', sysdate(), '');
