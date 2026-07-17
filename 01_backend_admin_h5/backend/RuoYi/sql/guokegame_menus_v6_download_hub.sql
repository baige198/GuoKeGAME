SET NAMES utf8mb4;

UPDATE sys_menu
SET menu_name = CONVERT(0xE4B88BE8BDBDE58D95E9A1B5 USING utf8mb4),
    url = '/gk/downloadHub',
    perms = 'gk:downloadHub:view',
    icon = 'fa fa-download',
    remark = 'download hub control',
    update_by = 'codex',
    update_time = sysdate()
WHERE menu_id = 2006;

UPDATE sys_menu
SET menu_name = CONVERT(0xE4B88BE8BDBDE9A1B5E69FA5E8AFA2 USING utf8mb4),
    perms = 'gk:downloadHub:list',
    update_by = 'codex',
    update_time = sysdate()
WHERE menu_id = 2050;

UPDATE sys_menu
SET menu_name = CONVERT(0xE4B88BE8BDBDE9A1B5E696B0E5A29E USING utf8mb4),
    perms = 'gk:downloadHub:add',
    update_by = 'codex',
    update_time = sysdate()
WHERE menu_id = 2051;

UPDATE sys_menu
SET menu_name = CONVERT(0xE4B88BE8BDBDE9A1B5E4BFAEE694B9 USING utf8mb4),
    perms = 'gk:downloadHub:edit',
    update_by = 'codex',
    update_time = sysdate()
WHERE menu_id = 2052;

UPDATE sys_menu
SET menu_name = CONVERT(0xE4B88BE8BDBDE9A1B5E588A0E999A4 USING utf8mb4),
    perms = 'gk:downloadHub:remove',
    update_by = 'codex',
    update_time = sysdate()
WHERE menu_id = 2053;
