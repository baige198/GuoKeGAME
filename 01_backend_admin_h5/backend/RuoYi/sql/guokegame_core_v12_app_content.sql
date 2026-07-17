CREATE TABLE IF NOT EXISTS `gk_app_category` (
  `category_id` bigint NOT NULL AUTO_INCREMENT,
  `parent_id` bigint DEFAULT NULL,
  `category_name` varchar(80) NOT NULL,
  `content_type` varchar(20) NOT NULL DEFAULT 'mobile_game',
  `sort_order` int NOT NULL DEFAULT 0,
  `status` char(1) NOT NULL DEFAULT '0',
  `create_by` varchar(64) DEFAULT '',
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(64) DEFAULT '',
  `update_time` datetime DEFAULT NULL,
  `remark` varchar(500) DEFAULT '',
  PRIMARY KEY (`category_id`),
  UNIQUE KEY `uk_gk_app_category_type_name` (`content_type`,`category_name`),
  KEY `idx_gk_app_category_status` (`status`),
  KEY `idx_gk_app_category_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='APP端二级分类';

CREATE TABLE IF NOT EXISTS `gk_app_content` (
  `content_id` bigint NOT NULL AUTO_INCREMENT,
  `content_name` varchar(160) NOT NULL,
  `sub_name` varchar(160) DEFAULT '',
  `content_type` varchar(20) NOT NULL DEFAULT 'mobile_game',
  `category_id` bigint DEFAULT NULL,
  `category_name` varchar(80) DEFAULT '',
  `summary` varchar(500) DEFAULT '',
  `description` text,
  `icon_url` varchar(500) DEFAULT '',
  `cover_url` varchar(500) DEFAULT '',
  `screenshot_urls_text` text,
  `tag_text` varchar(500) DEFAULT '',
  `version_name` varchar(80) DEFAULT '',
  `file_size_text` varchar(80) DEFAULT '',
  `package_name` varchar(160) DEFAULT '',
  `apk_download_url` longtext,
  `download_provider` varchar(80) DEFAULT '',
  `source_site` varchar(40) DEFAULT '',
  `source_url` varchar(1000) DEFAULT '',
  `score_value` decimal(4,1) DEFAULT 0,
  `publish_status` varchar(20) NOT NULL DEFAULT 'draft',
  `recommend_status` char(1) NOT NULL DEFAULT '0',
  `sort_order` int NOT NULL DEFAULT 0,
  `create_by` varchar(64) DEFAULT '',
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(64) DEFAULT '',
  `update_time` datetime DEFAULT NULL,
  `remark` varchar(500) DEFAULT '',
  PRIMARY KEY (`content_id`),
  UNIQUE KEY `uk_gk_app_content_source` (`source_url`(255)),
  KEY `idx_gk_app_content_category` (`category_id`),
  KEY `idx_gk_app_content_publish` (`publish_status`),
  KEY `idx_gk_app_content_type` (`content_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='APP端手机游戏和手机软件内容';

CREATE TABLE IF NOT EXISTS `gk_app_content_stat` (
  `content_id` bigint NOT NULL,
  `view_count` bigint NOT NULL DEFAULT 0,
  `download_count` bigint NOT NULL DEFAULT 0,
  `favorite_count` bigint NOT NULL DEFAULT 0,
  `last_view_at` datetime DEFAULT NULL,
  `last_download_at` datetime DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='APP端内容统计';

CREATE TABLE IF NOT EXISTS `gk_app_content_favorite` (
  `favorite_id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `content_id` bigint NOT NULL,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`favorite_id`),
  UNIQUE KEY `uk_gk_app_content_favorite_user_content` (`user_id`,`content_id`),
  KEY `idx_gk_app_content_favorite_content` (`content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='APP端内容收藏';

INSERT IGNORE INTO `gk_app_category` (`category_name`, `content_type`, `sort_order`, `status`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES
('角色扮演', 'mobile_game', 10, '0', 'system', NOW(), 'system', NOW()),
('动作射击', 'mobile_game', 20, '0', 'system', NOW(), 'system', NOW()),
('休闲益智', 'mobile_game', 30, '0', 'system', NOW(), 'system', NOW()),
('策略塔防', 'mobile_game', 40, '0', 'system', NOW(), 'system', NOW()),
('模拟经营', 'mobile_game', 50, '0', 'system', NOW(), 'system', NOW()),
('冒险解谜', 'mobile_game', 60, '0', 'system', NOW(), 'system', NOW()),
('工具', 'mobile_app', 10, '0', 'system', NOW(), 'system', NOW()),
('影音', 'mobile_app', 20, '0', 'system', NOW(), 'system', NOW()),
('社交', 'mobile_app', 30, '0', 'system', NOW(), 'system', NOW()),
('生活', 'mobile_app', 40, '0', 'system', NOW(), 'system', NOW());
