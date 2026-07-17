SET NAMES utf8mb4;

DELETE FROM sys_menu WHERE menu_id BETWEEN 2200 AND 2223;

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark) VALUES
(2200, '远程运营', 2000, 10, '#', '', 'M', '0', '1', '', 'fa fa-bullhorn', 'codex', sysdate(), '启动图、远程公告和轮播图管理'),
(2201, '启动图管理', 2200, 1, '/gk/remoteSplash', '', 'C', '0', '1', 'gk:remoteSplash:view', 'fa fa-picture-o', 'codex', sysdate(), '远程启动图管理'),
(2202, '远程公告', 2200, 2, '/gk/remoteNotice', '', 'C', '0', '1', 'gk:remoteNotice:view', 'fa fa-bell-o', 'codex', sysdate(), '远程公告管理'),
(2203, '轮播图管理', 2200, 3, '/gk/remoteBanner', '', 'C', '0', '1', 'gk:remoteBanner:view', 'fa fa-clone', 'codex', sysdate(), '首页轮播图管理'),
(2210, '启动图查询', 2201, 1, '#', '', 'F', '0', '1', 'gk:remoteSplash:list', '#', 'codex', sysdate(), ''),
(2211, '启动图新增', 2201, 2, '#', '', 'F', '0', '1', 'gk:remoteSplash:add', '#', 'codex', sysdate(), ''),
(2212, '启动图修改', 2201, 3, '#', '', 'F', '0', '1', 'gk:remoteSplash:edit', '#', 'codex', sysdate(), ''),
(2213, '启动图删除', 2201, 4, '#', '', 'F', '0', '1', 'gk:remoteSplash:remove', '#', 'codex', sysdate(), ''),
(2214, '公告查询', 2202, 1, '#', '', 'F', '0', '1', 'gk:remoteNotice:list', '#', 'codex', sysdate(), ''),
(2215, '公告新增', 2202, 2, '#', '', 'F', '0', '1', 'gk:remoteNotice:add', '#', 'codex', sysdate(), ''),
(2216, '公告修改', 2202, 3, '#', '', 'F', '0', '1', 'gk:remoteNotice:edit', '#', 'codex', sysdate(), ''),
(2217, '公告删除', 2202, 4, '#', '', 'F', '0', '1', 'gk:remoteNotice:remove', '#', 'codex', sysdate(), ''),
(2220, '轮播图查询', 2203, 1, '#', '', 'F', '0', '1', 'gk:remoteBanner:list', '#', 'codex', sysdate(), ''),
(2221, '轮播图新增', 2203, 2, '#', '', 'F', '0', '1', 'gk:remoteBanner:add', '#', 'codex', sysdate(), ''),
(2222, '轮播图修改', 2203, 3, '#', '', 'F', '0', '1', 'gk:remoteBanner:edit', '#', 'codex', sysdate(), ''),
(2223, '轮播图删除', 2203, 4, '#', '', 'F', '0', '1', 'gk:remoteBanner:remove', '#', 'codex', sysdate(), '');
