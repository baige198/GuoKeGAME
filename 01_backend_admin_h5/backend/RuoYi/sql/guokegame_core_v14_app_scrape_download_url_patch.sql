ALTER TABLE `gk_app_content`
  MODIFY COLUMN `apk_download_url` LONGTEXT;

ALTER TABLE `gk_app_scrape_task_item`
  MODIFY COLUMN `apk_download_url` LONGTEXT;
