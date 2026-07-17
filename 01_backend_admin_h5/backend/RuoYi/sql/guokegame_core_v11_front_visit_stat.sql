CREATE TABLE IF NOT EXISTS `gk_front_visit_stat` (
  `visit_id` bigint NOT NULL AUTO_INCREMENT COMMENT '访问记录ID',
  `visitor_id` varchar(64) NOT NULL COMMENT '前台访客ID',
  `page_key` varchar(64) NOT NULL DEFAULT 'home' COMMENT '页面标识',
  `route_path` varchar(255) DEFAULT '' COMMENT '前台路由',
  `referrer` varchar(500) DEFAULT '' COMMENT '来源地址',
  `screen_width` int DEFAULT NULL COMMENT '屏幕宽度',
  `screen_height` int DEFAULT NULL COMMENT '屏幕高度',
  `ipaddr` varchar(64) DEFAULT '' COMMENT '访问IP',
  `user_agent` varchar(255) DEFAULT '' COMMENT '浏览器UA',
  `create_time` datetime NOT NULL COMMENT '访问时间',
  PRIMARY KEY (`visit_id`),
  KEY `idx_gk_front_visit_time` (`create_time`),
  KEY `idx_gk_front_visit_visitor_time` (`visitor_id`,`create_time`),
  KEY `idx_gk_front_visit_page_time` (`page_key`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳前台访问统计表';
