CREATE TABLE IF NOT EXISTS gk_front_search_stat (
    game_id BIGINT NOT NULL PRIMARY KEY,
    game_name VARCHAR(255) NULL,
    last_keyword VARCHAR(255) NULL,
    search_count INT NOT NULL DEFAULT 0,
    last_search_at DATETIME NULL,
    create_time DATETIME NULL,
    update_time DATETIME NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET @gk_has_display_scene := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'gk_ranking_entry'
      AND COLUMN_NAME = 'display_scene'
);
SET @gk_sql := IF(
    @gk_has_display_scene = 0,
    'ALTER TABLE gk_ranking_entry ADD COLUMN display_scene VARCHAR(32) NOT NULL DEFAULT ''main'' AFTER display_cover_url',
    'SELECT 1'
);
PREPARE stmt FROM @gk_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
