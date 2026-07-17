SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `gk_api_token` (
  `token_id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `token_value` varchar(128) NOT NULL,
  `status` char(1) NOT NULL DEFAULT '0',
  `ip_addr` varchar(128) DEFAULT NULL,
  `device_info` varchar(255) DEFAULT NULL,
  `last_access_at` datetime DEFAULT NULL,
  `expire_at` datetime DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`token_id`),
  UNIQUE KEY `uk_gk_api_token_value` (`token_value`),
  KEY `idx_gk_api_token_user_id` (`user_id`),
  KEY `idx_gk_api_token_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Front API token sessions';
