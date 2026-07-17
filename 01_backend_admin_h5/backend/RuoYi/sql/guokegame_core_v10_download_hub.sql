SET NAMES utf8mb4;

ALTER TABLE `gk_client_version` ADD COLUMN `display_name` varchar(128) DEFAULT NULL COMMENT 'download hub display name' AFTER `release_notes`;
ALTER TABLE `gk_client_version` ADD COLUMN `short_label` varchar(32) DEFAULT NULL COMMENT 'download hub short label' AFTER `display_name`;
ALTER TABLE `gk_client_version` ADD COLUMN `icon_url` varchar(1000) DEFAULT NULL COMMENT 'download hub icon url' AFTER `short_label`;
ALTER TABLE `gk_client_version` ADD COLUMN `hero_image_url` varchar(1000) DEFAULT NULL COMMENT 'download hub hero image url' AFTER `icon_url`;
ALTER TABLE `gk_client_version` ADD COLUMN `intro_image_url` varchar(1000) DEFAULT NULL COMMENT 'download hub intro image url' AFTER `hero_image_url`;
ALTER TABLE `gk_client_version` ADD COLUMN `summary_text` varchar(500) DEFAULT NULL COMMENT 'download hub summary text' AFTER `intro_image_url`;
ALTER TABLE `gk_client_version` ADD COLUMN `cta_text` varchar(32) DEFAULT NULL COMMENT 'download hub cta text' AFTER `summary_text`;
ALTER TABLE `gk_client_version` ADD COLUMN `sort_order` int NOT NULL DEFAULT 0 COMMENT 'download hub sort order' AFTER `cta_text`;
ALTER TABLE `gk_client_version` ADD COLUMN `show_in_download_hub` char(1) NOT NULL DEFAULT '0' COMMENT '0 show 1 hide in download hub' AFTER `sort_order`;
