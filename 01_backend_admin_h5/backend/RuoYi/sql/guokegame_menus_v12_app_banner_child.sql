-- APP content pool remote banner child menu.
-- Put APP carousel management under "APP内容池" instead of using a button inside APP content list.

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2230, 'APP内容池', 2000, 10, '#', '', 'M', '0', '1', '', 'fa fa-mobile', 'codex', NOW(), 'APP端手机游戏和手机软件独立管理'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2230);

UPDATE sys_menu
SET menu_name = 'APP内容池',
    parent_id = 2000,
    order_num = 10,
    url = '#',
    menu_type = 'M',
    visible = '0',
    icon = 'fa fa-mobile',
    update_by = 'codex',
    update_time = NOW()
WHERE menu_id = 2230;

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2235, 'APP轮播图', 2230, 3, '/gk/appBanner', '', 'C', '0', '1', 'gk:appContent:view', 'fa fa-picture-o', 'codex', NOW(), 'APP端首页远程轮播图管理'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2235);

UPDATE sys_menu
SET menu_name = 'APP轮播图',
    parent_id = 2230,
    order_num = 3,
    url = '/gk/appBanner',
    menu_type = 'C',
    visible = '0',
    is_refresh = '1',
    perms = 'gk:appContent:view',
    icon = 'fa fa-picture-o',
    update_by = 'codex',
    update_time = NOW(),
    remark = 'APP端首页远程轮播图管理'
WHERE menu_id = 2235;

UPDATE sys_menu SET order_num = 4, update_by = 'codex', update_time = NOW() WHERE menu_id = 2233;
UPDATE sys_menu SET order_num = 5, update_by = 'codex', update_time = NOW() WHERE menu_id = 2234;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT role_id, 2235
FROM sys_role_menu
WHERE menu_id IN (2230, 2232);
