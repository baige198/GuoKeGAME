SET @admin_user := 'admin';

INSERT INTO gk_ranking_board
    (board_name, board_type, description, cover_url, status, sort_order, create_by, create_time, update_by, update_time, remark)
SELECT '热度上升', 'heat_rising', '前端榜单页的热度上升主榜。', '', '0', 10, @admin_user, sysdate(), @admin_user, sysdate(), 'seed'
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM gk_ranking_board WHERE board_type = 'heat_rising');

INSERT INTO gk_ranking_board
    (board_name, board_type, description, cover_url, status, sort_order, create_by, create_time, update_by, update_time, remark)
SELECT '下载最高', 'top_downloads', '前端榜单页的下载最高主榜。', '', '0', 20, @admin_user, sysdate(), @admin_user, sysdate(), 'seed'
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM gk_ranking_board WHERE board_type = 'top_downloads');

INSERT INTO gk_ranking_board
    (board_name, board_type, description, cover_url, status, sort_order, create_by, create_time, update_by, update_time, remark)
SELECT '口碑巅峰', 'top_rated', '前端榜单页的口碑巅峰主榜。', '', '0', 30, @admin_user, sysdate(), @admin_user, sysdate(), 'seed'
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM gk_ranking_board WHERE board_type = 'top_rated');

INSERT INTO gk_ranking_board
    (board_name, board_type, description, cover_url, status, sort_order, create_by, create_time, update_by, update_time, remark)
SELECT '热门榜单', 'hot_list', '前端热门榜单页使用的总榜。', '', '0', 40, @admin_user, sysdate(), @admin_user, sysdate(), 'seed'
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM gk_ranking_board WHERE board_type = 'hot_list');

DELETE e FROM gk_ranking_entry e
JOIN gk_ranking_board b ON b.board_id = e.board_id
WHERE b.remark = 'seed';

INSERT INTO gk_ranking_entry
    (board_id, game_id, rank_no, score, manual_weight, recommend_text, display_cover_url, status, create_by, create_time, update_by, update_time, remark)
SELECT b.board_id, g.game_id, t.rank_no, t.score, t.manual_weight, t.recommend_text, g.cover_url, '0', @admin_user, sysdate(), @admin_user, sysdate(), 'seed'
FROM gk_ranking_board b
JOIN (
    SELECT 1 AS rank_no, 212 AS game_id, 9.90 AS score, 100 AS manual_weight, '高分高热度，适合作为热度上升榜首位' AS recommend_text
    UNION ALL SELECT 2, 241, 9.80, 95, '近期讨论度高，适合作为热度上升榜前排'
    UNION ALL SELECT 3, 232, 9.80, 92, '剧情和口碑兼具，适合作为热度上升榜内容'
    UNION ALL SELECT 4, 224, 9.80, 88, '策略向作品，适合作为热度上升补位'
) t
JOIN gk_game g ON g.game_id = t.game_id
WHERE b.board_type = 'heat_rising';

INSERT INTO gk_ranking_entry
    (board_id, game_id, rank_no, score, manual_weight, recommend_text, display_cover_url, status, create_by, create_time, update_by, update_time, remark)
SELECT b.board_id, g.game_id, t.rank_no, t.score, t.manual_weight, t.recommend_text, g.cover_url, '0', @admin_user, sysdate(), @admin_user, sysdate(), 'seed'
FROM gk_ranking_board b
JOIN (
    SELECT 1 AS rank_no, 217 AS game_id, 9.70 AS score, 100 AS manual_weight, '站点资源完整，适合作为下载最高榜示例' AS recommend_text
    UNION ALL SELECT 2, 205, 9.70, 96, '移动端和桌面端覆盖面广，适合作为下载最高榜'
    UNION ALL SELECT 3, 206, 9.60, 94, '用户认知度高，适合作为下载榜长期展示'
    UNION ALL SELECT 4, 210, 9.30, 90, '纸片系视觉作品，适合作为下载榜补位'
) t
JOIN gk_game g ON g.game_id = t.game_id
WHERE b.board_type = 'top_downloads';

INSERT INTO gk_ranking_entry
    (board_id, game_id, rank_no, score, manual_weight, recommend_text, display_cover_url, status, create_by, create_time, update_by, update_time, remark)
SELECT b.board_id, g.game_id, t.rank_no, t.score, t.manual_weight, t.recommend_text, g.cover_url, '0', @admin_user, sysdate(), @admin_user, sysdate(), 'seed'
FROM gk_ranking_board b
JOIN (
    SELECT 1 AS rank_no, 212 AS game_id, 9.90 AS score, 100 AS manual_weight, '评分最高，适合作为口碑巅峰榜冠军' AS recommend_text
    UNION ALL SELECT 2, 241, 9.80, 97, '高评分和较新内容兼具，适合作为口碑榜'
    UNION ALL SELECT 3, 232, 9.80, 95, '剧情向评价稳定，适合作为口碑榜'
    UNION ALL SELECT 4, 224, 9.80, 93, '策略向高分作品，适合作为口碑榜补位'
) t
JOIN gk_game g ON g.game_id = t.game_id
WHERE b.board_type = 'top_rated';

INSERT INTO gk_ranking_entry
    (board_id, game_id, rank_no, score, manual_weight, recommend_text, display_cover_url, status, create_by, create_time, update_by, update_time, remark)
SELECT b.board_id, g.game_id, t.rank_no, t.score, t.manual_weight, t.recommend_text, g.cover_url, '0', @admin_user, sysdate(), @admin_user, sysdate(), 'seed'
FROM gk_ranking_board b
JOIN (
    SELECT 1 AS rank_no, 217 AS game_id, 9.70 AS score, 100 AS manual_weight, '适合作为热门榜单总榜冠军' AS recommend_text
    UNION ALL SELECT 2, 205, 9.70, 96, '热度和认知度都高，适合作为热门榜单'
    UNION ALL SELECT 3, 206, 9.60, 94, '兼具话题度和下载需求，适合作为热门榜单'
    UNION ALL SELECT 4, 190, 9.80, 92, '高分老牌作品，适合作为热门榜单补位'
) t
JOIN gk_game g ON g.game_id = t.game_id
WHERE b.board_type = 'hot_list';
