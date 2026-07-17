set foreign_key_checks = 0;

update gk_remote_banner set linked_game_id = null where linked_game_id is not null;
delete from gk_ranking_entry;
delete from gk_front_game_stat;
delete from gk_user_library;
delete from gk_user_favorite;
delete from gk_auto_fill_record;
delete from gk_game_category_rel;
delete from gk_game_asset;
delete from gk_game_download_source;
delete from gk_game_version;
delete from gk_batch_scrape_item;
delete from gk_batch_scrape_job;
delete from gk_game;

alter table gk_game auto_increment = 1;
alter table gk_batch_scrape_job auto_increment = 1;
alter table gk_batch_scrape_item auto_increment = 1;
alter table gk_game_version auto_increment = 1;
alter table gk_game_download_source auto_increment = 1;
alter table gk_game_asset auto_increment = 1;
alter table gk_game_category_rel auto_increment = 1;
alter table gk_auto_fill_record auto_increment = 1;

set foreign_key_checks = 1;
