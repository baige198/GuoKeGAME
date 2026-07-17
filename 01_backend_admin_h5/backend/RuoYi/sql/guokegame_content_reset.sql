-- GuoKeGAME content reset
-- Purpose: clear current game content while keeping system base and source-site config

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE `gk_auto_fill_record`;
TRUNCATE TABLE `gk_game_category_rel`;
TRUNCATE TABLE `gk_game_asset`;
TRUNCATE TABLE `gk_game_download_source`;
TRUNCATE TABLE `gk_game_version`;
TRUNCATE TABLE `gk_ranking_entry`;
TRUNCATE TABLE `gk_ranking_board`;
TRUNCATE TABLE `gk_user_library`;
TRUNCATE TABLE `gk_user_favorite`;
TRUNCATE TABLE `gk_user_profile`;
TRUNCATE TABLE `gk_game`;
TRUNCATE TABLE `gk_category`;

SET FOREIGN_KEY_CHECKS = 1;
