-- GuoKeGAME core business schema v1
-- Created at: 2026-04-17
-- Purpose:
-- 1. Support core backend MVP on top of RuoYi
-- 2. Keep scraping and enrichment as internal capabilities inside game publishing
-- 3. Support manual new-game creation and scrape-assisted new-game creation

SET NAMES utf8mb4;

DROP TABLE IF EXISTS `gk_auto_fill_record`;
DROP TABLE IF EXISTS `gk_game_asset`;
DROP TABLE IF EXISTS `gk_game_download_source`;
DROP TABLE IF EXISTS `gk_game_version`;
DROP TABLE IF EXISTS `gk_ranking_entry`;
DROP TABLE IF EXISTS `gk_ranking_board`;
DROP TABLE IF EXISTS `gk_user_library`;
DROP TABLE IF EXISTS `gk_user_favorite`;
DROP TABLE IF EXISTS `gk_user_profile`;
DROP TABLE IF EXISTS `gk_client_version`;
DROP TABLE IF EXISTS `gk_download_policy`;
DROP TABLE IF EXISTS `gk_category`;
DROP TABLE IF EXISTS `gk_source_site`;
DROP TABLE IF EXISTS `gk_game`;

CREATE TABLE `gk_source_site` (
  `source_site_id` bigint NOT NULL AUTO_INCREMENT COMMENT '采集站点ID',
  `site_code` varchar(64) NOT NULL COMMENT '站点编码',
  `site_name` varchar(128) NOT NULL COMMENT '站点名称',
  `base_url` varchar(512) DEFAULT NULL COMMENT '站点根地址',
  `search_url_template` varchar(512) DEFAULT NULL COMMENT '搜索地址模板',
  `detail_match_rule` varchar(512) DEFAULT NULL COMMENT '详情页匹配规则',
  `status` char(1) NOT NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`source_site_id`),
  UNIQUE KEY `uk_gk_source_site_code` (`site_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏采集站点表';

CREATE TABLE `gk_category` (
  `category_id` bigint NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `parent_id` bigint NOT NULL DEFAULT 0 COMMENT '父分类ID',
  `category_name` varchar(128) NOT NULL COMMENT '分类名称',
  `alias_name` varchar(128) DEFAULT NULL COMMENT '分类别名',
  `slug` varchar(128) DEFAULT NULL COMMENT '分类标识',
  `cover_url` varchar(512) DEFAULT NULL COMMENT '封面图',
  `icon_url` varchar(512) DEFAULT NULL COMMENT '图标',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT '排序值',
  `show_in_home` char(1) NOT NULL DEFAULT '0' COMMENT '首页展示（0是 1否）',
  `show_in_search` char(1) NOT NULL DEFAULT '0' COMMENT '搜索展示（0是 1否）',
  `status` char(1) NOT NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `description` varchar(500) DEFAULT NULL COMMENT '分类描述',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`category_id`),
  KEY `idx_gk_category_parent_id` (`parent_id`),
  KEY `idx_gk_category_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏分类表';

CREATE TABLE `gk_download_policy` (
  `policy_id` bigint NOT NULL AUTO_INCREMENT COMMENT '下载策略ID',
  `policy_name` varchar(128) NOT NULL COMMENT '策略名称',
  `policy_type` varchar(64) NOT NULL COMMENT '策略类型',
  `provider_scope` varchar(128) DEFAULT NULL COMMENT '适用网盘范围',
  `priority_strategy` varchar(128) DEFAULT NULL COMMENT '优先级策略',
  `fallback_enabled` char(1) NOT NULL DEFAULT '0' COMMENT '是否启用备用地址（0是 1否）',
  `login_required` char(1) NOT NULL DEFAULT '1' COMMENT '是否需要登录（0需要 1不需要）',
  `status` char(1) NOT NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `description` varchar(500) DEFAULT NULL COMMENT '描述',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`policy_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏下载策略表';

CREATE TABLE `gk_game` (
  `game_id` bigint NOT NULL AUTO_INCREMENT COMMENT '游戏ID',
  `game_name` varchar(200) NOT NULL COMMENT '游戏名称',
  `sub_name` varchar(200) DEFAULT NULL COMMENT '副标题',
  `alias_names` varchar(500) DEFAULT NULL COMMENT '别名集合',
  `slug` varchar(200) DEFAULT NULL COMMENT '唯一标识',
  `summary` varchar(500) DEFAULT NULL COMMENT '简短简介',
  `description` text COMMENT '详细介绍',
  `cover_url` varchar(512) DEFAULT NULL COMMENT '封面图',
  `icon_url` varchar(512) DEFAULT NULL COMMENT '图标',
  `tag_text` varchar(500) DEFAULT NULL COMMENT '标签文本',
  `developer_name` varchar(200) DEFAULT NULL COMMENT '开发商',
  `publisher_name` varchar(200) DEFAULT NULL COMMENT '发行商',
  `platform_text` varchar(200) DEFAULT NULL COMMENT '平台',
  `language_text` varchar(200) DEFAULT NULL COMMENT '语言',
  `publish_year` varchar(20) DEFAULT NULL COMMENT '发行年份',
  `primary_category_id` bigint DEFAULT NULL COMMENT '主分类ID',
  `source_type` varchar(32) NOT NULL DEFAULT 'manual' COMMENT '来源方式（manual scrape）',
  `source_site_id` bigint DEFAULT NULL COMMENT '采集站点ID',
  `source_url` varchar(512) DEFAULT NULL COMMENT '来源详情页地址',
  `source_keyword` varchar(255) DEFAULT NULL COMMENT '采集关键词',
  `auto_fill_status` varchar(32) NOT NULL DEFAULT 'draft' COMMENT '补全状态（draft scraped auto_filled pending_confirm confirmed failed）',
  `auto_fill_score` decimal(5,2) DEFAULT NULL COMMENT '补全置信度',
  `publish_status` varchar(32) NOT NULL DEFAULT 'draft' COMMENT '发布状态（draft pending published offline）',
  `current_version_id` bigint DEFAULT NULL COMMENT '当前版本ID',
  `recommend_status` char(1) NOT NULL DEFAULT '1' COMMENT '推荐状态（0推荐 1否）',
  `detail_health_status` varchar(32) NOT NULL DEFAULT 'normal' COMMENT '详情完整度状态',
  `published_at` datetime DEFAULT NULL COMMENT '上架时间',
  `offline_at` datetime DEFAULT NULL COMMENT '下架时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`game_id`),
  KEY `idx_gk_game_category_id` (`primary_category_id`),
  KEY `idx_gk_game_publish_status` (`publish_status`),
  KEY `idx_gk_game_source_site_id` (`source_site_id`),
  KEY `idx_gk_game_auto_fill_status` (`auto_fill_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏主表';

CREATE TABLE `gk_game_category_rel` (
  `rel_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'relation id',
  `game_id` bigint NOT NULL COMMENT 'game id',
  `category_id` bigint NOT NULL COMMENT 'category id',
  `is_primary` char(1) NOT NULL DEFAULT '1' COMMENT '0 primary 1 secondary',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT 'display order',
  `create_by` varchar(64) DEFAULT '' COMMENT 'created by',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT 'created time',
  `update_by` varchar(64) DEFAULT '' COMMENT 'updated by',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'updated time',
  `remark` varchar(500) DEFAULT NULL COMMENT 'remark',
  PRIMARY KEY (`rel_id`),
  UNIQUE KEY `uk_gk_game_category_rel_game_category` (`game_id`,`category_id`),
  KEY `idx_gk_game_category_rel_category_id` (`category_id`),
  KEY `idx_gk_game_category_rel_game_id` (`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='game category relation';

CREATE TABLE `gk_game_version` (
  `version_id` bigint NOT NULL AUTO_INCREMENT COMMENT '版本ID',
  `game_id` bigint NOT NULL COMMENT '游戏ID',
  `version_name` varchar(128) NOT NULL COMMENT '版本名称',
  `version_code` varchar(128) DEFAULT NULL COMMENT '版本号',
  `release_date` datetime DEFAULT NULL COMMENT '发布日期',
  `changelog` text COMMENT '更新说明',
  `file_size_text` varchar(64) DEFAULT NULL COMMENT '文件大小',
  `download_policy_id` bigint DEFAULT NULL COMMENT '下载策略ID',
  `is_current` char(1) NOT NULL DEFAULT '0' COMMENT '是否当前版本（0是 1否）',
  `status` char(1) NOT NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`version_id`),
  KEY `idx_gk_game_version_game_id` (`game_id`),
  KEY `idx_gk_game_version_policy_id` (`download_policy_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏版本表';

CREATE TABLE `gk_game_download_source` (
  `download_source_id` bigint NOT NULL AUTO_INCREMENT COMMENT '下载源ID',
  `version_id` bigint NOT NULL COMMENT '版本ID',
  `provider_name` varchar(128) NOT NULL COMMENT '网盘提供商',
  `provider_type` varchar(64) DEFAULT NULL COMMENT '提供商类型',
  `download_url` varchar(1000) NOT NULL COMMENT '下载地址',
  `extract_code` varchar(64) DEFAULT NULL COMMENT '提取码',
  `backup_url` varchar(1000) DEFAULT NULL COMMENT '备用地址',
  `priority` int NOT NULL DEFAULT 0 COMMENT '优先级',
  `is_active` char(1) NOT NULL DEFAULT '0' COMMENT '是否启用（0是 1否）',
  `check_status` varchar(32) NOT NULL DEFAULT 'unknown' COMMENT '检查状态',
  `last_checked_at` datetime DEFAULT NULL COMMENT '最近检查时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`download_source_id`),
  KEY `idx_gk_game_download_source_version_id` (`version_id`),
  KEY `idx_gk_game_download_source_active` (`is_active`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏下载源表';

CREATE TABLE `gk_game_asset` (
  `asset_id` bigint NOT NULL AUTO_INCREMENT COMMENT '资源ID',
  `game_id` bigint NOT NULL COMMENT '游戏ID',
  `asset_type` varchar(32) NOT NULL COMMENT '资源类型（cover icon screenshot）',
  `asset_url` varchar(1000) NOT NULL COMMENT '资源地址',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT '排序值',
  `is_primary` char(1) NOT NULL DEFAULT '1' COMMENT '是否主资源（0是 1否）',
  `source_site_id` bigint DEFAULT NULL COMMENT '来源站点ID',
  `source_url` varchar(1000) DEFAULT NULL COMMENT '来源地址',
  `status` char(1) NOT NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`asset_id`),
  KEY `idx_gk_game_asset_game_id` (`game_id`),
  KEY `idx_gk_game_asset_type` (`asset_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏资源表';

CREATE TABLE `gk_ranking_board` (
  `board_id` bigint NOT NULL AUTO_INCREMENT COMMENT '榜单ID',
  `board_name` varchar(128) NOT NULL COMMENT '榜单名称',
  `board_type` varchar(64) DEFAULT NULL COMMENT '榜单类型',
  `description` varchar(500) DEFAULT NULL COMMENT '榜单说明',
  `cover_url` varchar(512) DEFAULT NULL COMMENT '榜单封面',
  `status` char(1) NOT NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT '排序值',
  `publish_start_at` datetime DEFAULT NULL COMMENT '生效开始时间',
  `publish_end_at` datetime DEFAULT NULL COMMENT '生效结束时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`board_id`),
  KEY `idx_gk_ranking_board_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏榜单表';

CREATE TABLE `gk_ranking_entry` (
  `entry_id` bigint NOT NULL AUTO_INCREMENT COMMENT '榜单条目ID',
  `board_id` bigint NOT NULL COMMENT '榜单ID',
  `game_id` bigint NOT NULL COMMENT '游戏ID',
  `rank_no` int NOT NULL COMMENT '排名',
  `score` decimal(8,2) DEFAULT NULL COMMENT '评分',
  `manual_weight` int NOT NULL DEFAULT 0 COMMENT '人工权重',
  `recommend_text` varchar(500) DEFAULT NULL COMMENT '推荐语',
  `display_cover_url` varchar(512) DEFAULT NULL COMMENT '展示封面',
  `status` char(1) NOT NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `effective_at` datetime DEFAULT NULL COMMENT '生效时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`entry_id`),
  KEY `idx_gk_ranking_entry_board_id` (`board_id`),
  KEY `idx_gk_ranking_entry_game_id` (`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏榜单条目表';

CREATE TABLE `gk_user_profile` (
  `profile_id` bigint NOT NULL AUTO_INCREMENT COMMENT '资料ID',
  `user_id` bigint NOT NULL COMMENT '前端用户ID',
  `username` varchar(64) DEFAULT NULL COMMENT '用户名',
  `nickname` varchar(128) DEFAULT NULL COMMENT '昵称',
  `avatar_url` varchar(512) DEFAULT NULL COMMENT '头像',
  `email` varchar(128) DEFAULT NULL COMMENT '邮箱',
  `mobile` varchar(32) DEFAULT NULL COMMENT '手机号',
  `gender` char(1) DEFAULT '0' COMMENT '性别（0未知 1男 2女）',
  `birthday` date DEFAULT NULL COMMENT '生日',
  `bio` varchar(500) DEFAULT NULL COMMENT '签名',
  `status` char(1) NOT NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `favorites_count` int NOT NULL DEFAULT 0 COMMENT '收藏数',
  `library_count` int NOT NULL DEFAULT 0 COMMENT '游戏库数量',
  `last_login_ip` varchar(128) DEFAULT NULL COMMENT '最近登录IP',
  `last_login_at` datetime DEFAULT NULL COMMENT '最近登录时间',
  `notice_pref_json` text COMMENT '通知偏好',
  `privacy_pref_json` text COMMENT '隐私设置',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`profile_id`),
  UNIQUE KEY `uk_gk_user_profile_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏前端用户资料表';

CREATE TABLE `gk_user_favorite` (
  `favorite_id` bigint NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
  `user_id` bigint NOT NULL COMMENT '前端用户ID',
  `game_id` bigint NOT NULL COMMENT '游戏ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (`favorite_id`),
  UNIQUE KEY `uk_gk_user_favorite_user_game` (`user_id`,`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏收藏表';

CREATE TABLE `gk_user_library` (
  `library_id` bigint NOT NULL AUTO_INCREMENT COMMENT '游戏库ID',
  `user_id` bigint NOT NULL COMMENT '前端用户ID',
  `game_id` bigint NOT NULL COMMENT '游戏ID',
  `version_id` bigint DEFAULT NULL COMMENT '版本ID',
  `library_status` varchar(32) NOT NULL DEFAULT 'normal' COMMENT '游戏库状态',
  `last_download_at` datetime DEFAULT NULL COMMENT '最近下载时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`library_id`),
  UNIQUE KEY `uk_gk_user_library_user_game` (`user_id`,`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏库表';

CREATE TABLE `gk_client_version` (
  `client_version_id` bigint NOT NULL AUTO_INCREMENT COMMENT '客户端版本ID',
  `channel` varchar(64) NOT NULL COMMENT '渠道',
  `platform` varchar(64) NOT NULL COMMENT '平台',
  `version_name` varchar(64) NOT NULL COMMENT '版本名称',
  `version_code` varchar(64) NOT NULL COMMENT '版本号',
  `build_no` varchar(64) DEFAULT NULL COMMENT '构建号',
  `download_url` varchar(1000) NOT NULL COMMENT '下载地址',
  `release_notes` text COMMENT '更新说明',
  `force_update` char(1) NOT NULL DEFAULT '1' COMMENT '是否强制更新（0是 1否）',
  `min_supported_version` varchar(64) DEFAULT NULL COMMENT '最低兼容版本',
  `is_current` char(1) NOT NULL DEFAULT '1' COMMENT '是否当前生效（0是 1否）',
  `status` char(1) NOT NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `published_at` datetime DEFAULT NULL COMMENT '发布时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`client_version_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏客户端版本表';

CREATE TABLE `gk_auto_fill_record` (
  `fill_record_id` bigint NOT NULL AUTO_INCREMENT COMMENT '补全记录ID',
  `game_id` bigint NOT NULL COMMENT '游戏ID',
  `source_mode` varchar(32) NOT NULL DEFAULT 'manual' COMMENT '来源模式（manual scrape）',
  `source_site_id` bigint DEFAULT NULL COMMENT '采集站点ID',
  `input_name` varchar(200) DEFAULT NULL COMMENT '输入名称',
  `input_download_url` varchar(1000) DEFAULT NULL COMMENT '输入下载链接',
  `input_source_url` varchar(1000) DEFAULT NULL COMMENT '输入采集链接',
  `input_keyword` varchar(255) DEFAULT NULL COMMENT '输入关键词',
  `matched_url` varchar(1000) DEFAULT NULL COMMENT '匹配到的详情页',
  `fill_result_json` longtext COMMENT '补全结果JSON',
  `fill_status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '补全状态',
  `review_status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT '确认状态',
  `review_note` varchar(500) DEFAULT NULL COMMENT '确认备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`fill_record_id`),
  KEY `idx_gk_auto_fill_record_game_id` (`game_id`),
  KEY `idx_gk_auto_fill_record_status` (`fill_status`,`review_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳游戏自动补全记录表';

ALTER TABLE `gk_game`
  ADD CONSTRAINT `fk_gk_game_source_site` FOREIGN KEY (`source_site_id`) REFERENCES `gk_source_site` (`source_site_id`);

ALTER TABLE `gk_game_version`
  ADD CONSTRAINT `fk_gk_game_version_game` FOREIGN KEY (`game_id`) REFERENCES `gk_game` (`game_id`),
  ADD CONSTRAINT `fk_gk_game_version_policy` FOREIGN KEY (`download_policy_id`) REFERENCES `gk_download_policy` (`policy_id`);

ALTER TABLE `gk_game_download_source`
  ADD CONSTRAINT `fk_gk_game_download_source_version` FOREIGN KEY (`version_id`) REFERENCES `gk_game_version` (`version_id`);

ALTER TABLE `gk_game_asset`
  ADD CONSTRAINT `fk_gk_game_asset_game` FOREIGN KEY (`game_id`) REFERENCES `gk_game` (`game_id`),
  ADD CONSTRAINT `fk_gk_game_asset_source_site` FOREIGN KEY (`source_site_id`) REFERENCES `gk_source_site` (`source_site_id`);

ALTER TABLE `gk_ranking_entry`
  ADD CONSTRAINT `fk_gk_ranking_entry_board` FOREIGN KEY (`board_id`) REFERENCES `gk_ranking_board` (`board_id`),
  ADD CONSTRAINT `fk_gk_ranking_entry_game` FOREIGN KEY (`game_id`) REFERENCES `gk_game` (`game_id`);

ALTER TABLE `gk_auto_fill_record`
  ADD CONSTRAINT `fk_gk_auto_fill_record_game` FOREIGN KEY (`game_id`) REFERENCES `gk_game` (`game_id`),
  ADD CONSTRAINT `fk_gk_auto_fill_record_source_site` FOREIGN KEY (`source_site_id`) REFERENCES `gk_source_site` (`source_site_id`);

ALTER TABLE `gk_game`
  ADD CONSTRAINT `fk_gk_game_current_version` FOREIGN KEY (`current_version_id`) REFERENCES `gk_game_version` (`version_id`);
