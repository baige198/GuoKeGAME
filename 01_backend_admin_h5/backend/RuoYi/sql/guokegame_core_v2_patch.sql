SET NAMES utf8mb4;

ALTER TABLE gk_game
    ADD COLUMN game_type_text varchar(200) DEFAULT NULL COMMENT '游戏类型' AFTER publish_year,
    ADD COLUMN score_value decimal(4,2) DEFAULT NULL COMMENT '游戏评分' AFTER game_type_text;
