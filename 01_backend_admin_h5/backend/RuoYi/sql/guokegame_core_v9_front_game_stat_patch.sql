CREATE TABLE IF NOT EXISTS `gk_front_game_stat` (
  `game_id` bigint NOT NULL COMMENT '游戏ID',
  `view_count` bigint NOT NULL DEFAULT 0 COMMENT '详情浏览次数',
  `transfer_count` bigint NOT NULL DEFAULT 0 COMMENT '网盘转存点击次数',
  `last_view_at` datetime DEFAULT NULL COMMENT '最近浏览时间',
  `last_transfer_at` datetime DEFAULT NULL COMMENT '最近转存点击时间',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果壳前台游戏行为统计表';
