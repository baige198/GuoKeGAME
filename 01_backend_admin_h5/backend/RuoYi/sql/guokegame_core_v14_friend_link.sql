CREATE TABLE IF NOT EXISTS gk_friend_link (
    link_id BIGINT NOT NULL AUTO_INCREMENT,
    link_name VARCHAR(80) NOT NULL,
    link_url VARCHAR(500) NOT NULL,
    status CHAR(1) NOT NULL DEFAULT '0',
    sort_order INT NOT NULL DEFAULT 0,
    create_by VARCHAR(64) DEFAULT '',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(64) DEFAULT '',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark VARCHAR(500) DEFAULT '',
    PRIMARY KEY (link_id),
    KEY idx_gk_friend_link_status (status),
    KEY idx_gk_friend_link_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2224, '友情链接', 2200, 4, '/gk/friendLink', '', 'C', '0', '1', 'gk:friendLink:view', 'fa fa-link', 'codex', NOW(), 'H5友情链接管理'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2224);

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2225, '友情链接查询', 2224, 1, '#', '', 'F', '0', '1', 'gk:friendLink:list', '#', 'codex', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2225);

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2226, '友情链接新增', 2224, 2, '#', '', 'F', '0', '1', 'gk:friendLink:add', '#', 'codex', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2226);

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2227, '友情链接修改', 2224, 3, '#', '', 'F', '0', '1', 'gk:friendLink:edit', '#', 'codex', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2227);

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark)
SELECT 2228, '友情链接删除', 2224, 4, '#', '', 'F', '0', '1', 'gk:friendLink:remove', '#', 'codex', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2228);
