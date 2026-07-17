SET NAMES utf8mb4;

DELETE FROM sys_menu WHERE menu_id BETWEEN 2000 AND 2030;

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark) VALUES
(2000, '果壳运营', 0, 5, '#', '', 'M', '0', '1', '', 'fa fa-rocket', 'codex', sysdate(), '果壳游戏核心业务菜单'),
(2001, '工作台', 2000, 1, '/gk/dashboard', '', 'C', '0', '1', 'gk:dashboard:view', 'fa fa-dashboard', 'codex', sysdate(), '核心工作台'),
(2002, '游戏管理', 2000, 2, '/gk/game', '', 'C', '0', '1', 'gk:game:view', 'fa fa-gamepad', 'codex', sysdate(), '游戏管理'),
(2003, '分类管理', 2000, 3, '/gk/category', '', 'C', '0', '1', 'gk:category:view', 'fa fa-tags', 'codex', sysdate(), '分类管理'),
(2004, '下载策略', 2000, 4, '/gk/downloadPolicy', '', 'C', '0', '1', 'gk:downloadPolicy:view', 'fa fa-cloud-download', 'codex', sysdate(), '下载策略'),
(2010, '游戏查询', 2002, 1, '#', '', 'F', '0', '1', 'gk:game:list', '#', 'codex', sysdate(), ''),
(2011, '游戏新增', 2002, 2, '#', '', 'F', '0', '1', 'gk:game:add', '#', 'codex', sysdate(), ''),
(2012, '游戏修改', 2002, 3, '#', '', 'F', '0', '1', 'gk:game:edit', '#', 'codex', sysdate(), ''),
(2013, '游戏删除', 2002, 4, '#', '', 'F', '0', '1', 'gk:game:remove', '#', 'codex', sysdate(), ''),
(2020, '分类查询', 2003, 1, '#', '', 'F', '0', '1', 'gk:category:list', '#', 'codex', sysdate(), ''),
(2021, '分类新增', 2003, 2, '#', '', 'F', '0', '1', 'gk:category:add', '#', 'codex', sysdate(), ''),
(2022, '分类修改', 2003, 3, '#', '', 'F', '0', '1', 'gk:category:edit', '#', 'codex', sysdate(), ''),
(2023, '分类删除', 2003, 4, '#', '', 'F', '0', '1', 'gk:category:remove', '#', 'codex', sysdate(), ''),
(2030, '策略查询', 2004, 1, '#', '', 'F', '0', '1', 'gk:downloadPolicy:list', '#', 'codex', sysdate(), ''),
(2031, '策略新增', 2004, 2, '#', '', 'F', '0', '1', 'gk:downloadPolicy:add', '#', 'codex', sysdate(), ''),
(2032, '策略修改', 2004, 3, '#', '', 'F', '0', '1', 'gk:downloadPolicy:edit', '#', 'codex', sysdate(), ''),
(2033, '策略删除', 2004, 4, '#', '', 'F', '0', '1', 'gk:downloadPolicy:remove', '#', 'codex', sysdate(), '');
