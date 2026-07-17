-- 果壳运营后台菜单收口补丁
-- 目标：
-- 1. 隐藏与当前项目无关的顶层菜单与子菜单
-- 2. 将适合当前项目的系统管理/系统监控功能归并到“果壳运营”下
-- 3. 不改动现有路由、权限标识和控制器，仅调整菜单归属、显示与命名

START TRANSACTION;

-- 新增“权限配置 / 系统支撑 / 平台运维”三个分组菜单（如不存在则插入）
INSERT INTO sys_menu
    (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2100, '权限配置', 2000, 90, '#', '', 'M', '0', '1', '', 'fa fa-shield', 'codex', NOW(), '果壳运营后台权限与账号配置'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2100);

INSERT INTO sys_menu
    (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2101, '系统支撑', 2000, 91, '#', '', 'M', '0', '1', '', 'fa fa-cogs', 'codex', NOW(), '果壳运营后台参数、公告与任务配置'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2101);

INSERT INTO sys_menu
    (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2102, '平台运维', 2000, 92, '#', '', 'M', '0', '1', '', 'fa fa-line-chart', 'codex', NOW(), '果壳运营后台在线会话、监控与日志'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2102);

-- 顶层菜单隐藏，保留“果壳运营”作为唯一主入口
UPDATE sys_menu
SET visible = '1',
    update_by = 'codex',
    update_time = NOW(),
    remark = '已归并到果壳运营或当前阶段隐藏'
WHERE menu_id IN (1, 2, 3, 4, 108);

-- 隐藏当前项目无关或暂不暴露的菜单
UPDATE sys_menu
SET visible = '1',
    update_by = 'codex',
    update_time = NOW(),
    remark = '当前阶段隐藏'
WHERE menu_id IN (103, 104, 111, 114, 115, 116);

-- 权限配置
UPDATE sys_menu
SET parent_id = 2100,
    order_num = CASE menu_id
        WHEN 100 THEN 1
        WHEN 101 THEN 2
        WHEN 102 THEN 3
        ELSE order_num
    END,
    menu_name = CASE menu_id
        WHEN 100 THEN '后台账号'
        WHEN 101 THEN '权限角色'
        WHEN 102 THEN '菜单配置'
        ELSE menu_name
    END,
    visible = '0',
    update_by = 'codex',
    update_time = NOW(),
    remark = '已归并到果壳运营 > 权限配置'
WHERE menu_id IN (100, 101, 102);

-- 系统支撑
UPDATE sys_menu
SET parent_id = 2101,
    order_num = CASE menu_id
        WHEN 107 THEN 1
        WHEN 106 THEN 2
        WHEN 105 THEN 3
        WHEN 110 THEN 4
        ELSE order_num
    END,
    menu_name = CASE menu_id
        WHEN 107 THEN '运营公告'
        WHEN 106 THEN '系统参数'
        WHEN 105 THEN '字典配置'
        WHEN 110 THEN '定时任务'
        ELSE menu_name
    END,
    visible = '0',
    update_by = 'codex',
    update_time = NOW(),
    remark = '已归并到果壳运营 > 系统支撑'
WHERE menu_id IN (105, 106, 107, 110);

-- 平台运维
UPDATE sys_menu
SET parent_id = 2102,
    order_num = CASE menu_id
        WHEN 109 THEN 1
        WHEN 112 THEN 2
        WHEN 113 THEN 3
        WHEN 500 THEN 4
        WHEN 501 THEN 5
        ELSE order_num
    END,
    menu_name = CASE menu_id
        WHEN 109 THEN '在线会话'
        WHEN 112 THEN '服务监控'
        WHEN 113 THEN '缓存监控'
        WHEN 500 THEN '操作日志'
        WHEN 501 THEN '登录日志'
        ELSE menu_name
    END,
    visible = '0',
    update_by = 'codex',
    update_time = NOW(),
    remark = '已归并到果壳运营 > 平台运维'
WHERE menu_id IN (109, 112, 113, 500, 501);

COMMIT;
