SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `gk_batch_scrape_job` (
  `job_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Batch scrape job ID',
  `source_site_id` bigint NOT NULL COMMENT 'Source site ID',
  `site_code` varchar(64) NOT NULL COMMENT 'Source site code',
  `site_name` varchar(128) NOT NULL COMMENT 'Source site name',
  `list_page_url` varchar(1000) NOT NULL COMMENT 'List page URL',
  `requested_page_no` int DEFAULT NULL COMMENT 'Requested page number',
  `detected_page_label` varchar(64) DEFAULT NULL COMMENT 'Detected page label',
  `job_status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT 'Job status',
  `total_items` int NOT NULL DEFAULT 0 COMMENT 'Total items',
  `success_count` int NOT NULL DEFAULT 0 COMMENT 'Success count',
  `failed_count` int NOT NULL DEFAULT 0 COMMENT 'Failed count',
  `skipped_count` int NOT NULL DEFAULT 0 COMMENT 'Skipped count',
  `create_by` varchar(64) DEFAULT '' COMMENT 'Created by',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
  `update_by` varchar(64) DEFAULT '' COMMENT 'Updated by',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
  `remark` varchar(500) DEFAULT NULL COMMENT 'Remark',
  PRIMARY KEY (`job_id`),
  KEY `idx_gk_batch_scrape_job_site_status` (`source_site_id`, `job_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Batch scrape jobs';

CREATE TABLE IF NOT EXISTS `gk_batch_scrape_item` (
  `item_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Batch scrape item ID',
  `job_id` bigint NOT NULL COMMENT 'Parent job ID',
  `detail_url` varchar(1000) NOT NULL COMMENT 'Detail page URL',
  `item_title` varchar(300) DEFAULT NULL COMMENT 'List item title',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT 'Sort order',
  `item_status` varchar(32) NOT NULL DEFAULT 'pending' COMMENT 'Item status',
  `created_game_id` bigint DEFAULT NULL COMMENT 'Created game ID',
  `error_message` varchar(500) DEFAULT NULL COMMENT 'Error message',
  `create_by` varchar(64) DEFAULT '' COMMENT 'Created by',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
  `update_by` varchar(64) DEFAULT '' COMMENT 'Updated by',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
  PRIMARY KEY (`item_id`),
  KEY `idx_gk_batch_scrape_item_job` (`job_id`),
  KEY `idx_gk_batch_scrape_item_status` (`item_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Batch scrape items';

SET @fk_exists = (
  SELECT COUNT(*)
  FROM information_schema.TABLE_CONSTRAINTS
  WHERE CONSTRAINT_SCHEMA = DATABASE()
    AND TABLE_NAME = 'gk_batch_scrape_item'
    AND CONSTRAINT_NAME = 'fk_gk_batch_scrape_item_job'
);

SET @fk_sql = IF(
  @fk_exists = 0,
  'ALTER TABLE `gk_batch_scrape_item` ADD CONSTRAINT `fk_gk_batch_scrape_item_job` FOREIGN KEY (`job_id`) REFERENCES `gk_batch_scrape_job` (`job_id`)',
  'SELECT 1'
);

PREPARE stmt FROM @fk_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
