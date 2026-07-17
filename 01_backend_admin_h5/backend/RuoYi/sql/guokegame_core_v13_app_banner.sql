-- Independent APP carousel table.
-- APP home banners are stored separately from H5 remote banners.

CREATE TABLE IF NOT EXISTS gk_app_banner (
    banner_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    banner_title VARCHAR(100) DEFAULT '',
    banner_label VARCHAR(40) DEFAULT '',
    banner_summary VARCHAR(255) DEFAULT '',
    image_url VARCHAR(500) DEFAULT '',
    image_source_type VARCHAR(20) DEFAULT 'remote',
    target_url VARCHAR(500) DEFAULT '',
    button_text VARCHAR(30) DEFAULT '查看详情',
    theme_name VARCHAR(30) DEFAULT 'primary',
    source_type VARCHAR(30) DEFAULT 'content',
    linked_content_id BIGINT DEFAULT NULL,
    active_from DATETIME NULL,
    active_to DATETIME NULL,
    status CHAR(1) NOT NULL DEFAULT '0',
    sort_order INT NOT NULL DEFAULT 0,
    create_by VARCHAR(64) DEFAULT '',
    create_time DATETIME NULL,
    update_by VARCHAR(64) DEFAULT '',
    update_time DATETIME NULL,
    remark VARCHAR(500) DEFAULT '',
    KEY idx_gk_app_banner_status (status),
    KEY idx_gk_app_banner_time (active_from, active_to),
    KEY idx_gk_app_banner_sort (sort_order),
    KEY idx_gk_app_banner_content (linked_content_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

UPDATE sys_menu
SET url = '/gk/appBanner',
    perms = 'gk:appContent:view',
    update_by = 'codex',
    update_time = NOW()
WHERE menu_id = 2235;
