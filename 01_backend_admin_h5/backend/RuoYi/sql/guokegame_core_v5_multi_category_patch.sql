CREATE TABLE IF NOT EXISTS `gk_game_category_rel` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='game category relation';

INSERT INTO `gk_game_category_rel`
(`game_id`, `category_id`, `is_primary`, `sort_order`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
SELECT
  g.`game_id`,
  g.`primary_category_id`,
  '0',
  0,
  COALESCE(NULLIF(g.`create_by`, ''), 'system'),
  COALESCE(g.`create_time`, NOW()),
  COALESCE(NULLIF(g.`update_by`, ''), COALESCE(NULLIF(g.`create_by`, ''), 'system')),
  COALESCE(g.`update_time`, NOW()),
  'backfill from primary category'
FROM `gk_game` g
WHERE g.`primary_category_id` IS NOT NULL
  AND NOT EXISTS (
    SELECT 1
    FROM `gk_game_category_rel` r
    WHERE r.`game_id` = g.`game_id`
      AND r.`category_id` = g.`primary_category_id`
  );
