-- GuoKeGAME source sites seed
-- Updated at: 2026-06-26

SET NAMES utf8mb4;

INSERT INTO `gk_source_site`
(`site_code`, `site_name`, `base_url`, `search_url_template`, `detail_match_rule`, `status`, `remark`, `create_by`)
VALUES
('touchgal', 'TouchGal', 'https://www.touchgal.ink', 'https://www.touchgal.ink/galgame?s={keyword}', '/galgame', '0', 'Galgame resource site for detail enrichment', 'codex'),
('vigame', 'Vigame', 'https://www.sjbyouxi.top', 'https://www.sjbyouxi.top/?s={keyword}', '/archives', '0', 'Independent game download site for titles, summaries and screenshots', 'codex'),
('steambk', 'SteamBK', 'https://www.steambk.com', 'https://www.steambk.com/?s={keyword}', '/game', '0', 'Steam game resource site for version, cover and tag candidates', 'codex'),
('ycyshe', 'Ycyshe', 'https://www.ycyshe.com', 'https://www.ycyshe.com/?s={keyword}', '/archives', '0', 'General resource site for covers, summaries, screenshots and copy enrichment', 'codex')
ON DUPLICATE KEY UPDATE
`site_name` = VALUES(`site_name`),
`base_url` = VALUES(`base_url`),
`search_url_template` = VALUES(`search_url_template`),
`detail_match_rule` = VALUES(`detail_match_rule`),
`status` = VALUES(`status`),
`remark` = VALUES(`remark`),
`update_by` = 'codex',
`update_time` = CURRENT_TIMESTAMP;
