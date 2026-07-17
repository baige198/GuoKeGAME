package com.ruoyi.system.service.app;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

@Service
public class GkAppContentService
{
    private static final int SCRAPE_LIMIT = 60;
    private static final Pattern G87_DETAIL_ID_PATTERN = Pattern.compile("/(?:youxi|az)/(\\d+)\\.html", Pattern.CASE_INSENSITIVE);
    private static final String TABLE_H5_RANK_MESSAGES = "gk_h5_rank_message";
    private static final Pattern APP_DETAIL_PATTERN = Pattern.compile("href=[\"']([^\"']+)[\"'][^>]*>\\s*(?:<img[^>]+>)?\\s*([^<]{1,80})", Pattern.CASE_INSENSITIVE);
    private static final Pattern IMAGE_PATTERN = Pattern.compile("<img[^>]+(?:src|data-src|data-original|lay-src)=[\"']([^\"']+)[\"'][^>]*(?:alt=[\"']([^\"']*)[\"'])?", Pattern.CASE_INSENSITIVE);
    private static final Pattern APK_PATTERN = Pattern.compile("((?:https?:)?//[^\\s\"'<>]+?\\.apk(?:\\?[^\\s\"'<>]*)?)", Pattern.CASE_INSENSITIVE);
    private static final Pattern SIZE_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?\\s*(?:M|MB|G|GB|K|KB))", Pattern.CASE_INSENSITIVE);
    private static final Pattern DOWNBTN_PATTERN = Pattern.compile("class=[\"'][^\"']*downbtn[^\"']*[\"'][^>]*id=[\"']?(\\d+)[\"']?[^>]*type=[\"']?(\\d+)[\"']?", Pattern.CASE_INSENSITIVE);
    private static final Pattern JSON_AND_URL_PATTERN = Pattern.compile("\"and_url\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern JSON_NAME_PATTERN = Pattern.compile("\"name\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern JSON_TYPE_PATTERN = Pattern.compile("\"type\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern JSON_SIZE_PATTERN = Pattern.compile("\"and_size\"\\s*:\\s*\"?([^\",}]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern JSON_PKG_PATTERN = Pattern.compile("\"and_pkgname\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern GHXI_PUBLIC_DOWNLOAD_PATTERN = Pattern.compile("https?://[^\\s\"'<>]*?(?:pan\\.quark\\.cn|pan\\.xunlei\\.com|ct\\.ghpym\\.com|123pan\\.com|lanzou[a-z]?\\.com|github\\.com)[^\\s\"'<>]*", Pattern.CASE_INSENSITIVE);
    private static final Pattern GHXI_DIRECT_CANDIDATE_PATTERN = Pattern.compile("https?://[^\\s\"'<>]*?(?:mycsdn\\.cn|jmp\\.php|\\.apk)[^\\s\"'<>]*", Pattern.CASE_INSENSITIVE);
    private static final Pattern GHXI_OD_SRC_PATTERN = Pattern.compile("class=[\"'][^\"']*\\bgh-od-download\\b[^\"']*[\"'][^>]*\\bdata-src=[\"']([^\"']+)[\"'][^>]*", Pattern.CASE_INSENSITIVE);
    private static final Pattern GHXI_OD_SRC_REVERSED_PATTERN = Pattern.compile("\\bdata-src=[\"']([^\"']+)[\"'][^>]*class=[\"'][^\"']*\\bgh-od-download\\b[^\"']*[\"']", Pattern.CASE_INSENSITIVE);
    private static final Pattern GHXI_OD_POST_ID_PATTERN = Pattern.compile("class=[\"'][^\"']*\\bgh-od-download\\b[^\"']*[\"'][^>]*\\bdata-post-id=[\"']?(\\d+)[\"']?[^>]*|\\bdata-post-id=[\"']?(\\d+)[\"']?[^>]*class=[\"'][^\"']*\\bgh-od-download\\b[^\"']*[\"']", Pattern.CASE_INSENSITIVE);
    private static final Pattern GHXI_VIPDOWN_C_PATTERN = Pattern.compile("action\\s*:\\s*['\"]vipdown_getvipdown['\"][\\s\\S]{0,500}?\\bc\\s*:\\s*['\"]([^'\"]+)['\"]", Pattern.CASE_INSENSITIVE);
    private static final Pattern GHXI_POST_ID_PATTERN = Pattern.compile("(?:post_id[\"']?\\s*[:=]\\s*[\"']?|postid-)(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern GHXI_LIST_ITEM_PATTERN = Pattern.compile("<li\\s+class=[\"'][^\"']*\\bitem\\b[^\"']*[\"'][^>]*>([\\s\\S]*?)</li>", Pattern.CASE_INSENSITIVE);
    private static final Pattern GHXI_POST_LOOP_PATTERN = Pattern.compile("<ul\\s+class=[\"'][^\"']*\\bpost-loop\\b[^\"']*[\"'][^>]*>([\\s\\S]*?)</ul>", Pattern.CASE_INSENSITIVE);
    private static final Pattern GHXI_HREF_PATTERN = Pattern.compile("<a[^>]+href=[\"']([^\"']+)[\"'][^>]*>([\\s\\S]*?)</a>", Pattern.CASE_INSENSITIVE);
    private static final String[][] GAME_CATEGORIES = {
        {"角色扮演"}, {"动作格斗"}, {"休闲益智"}, {"枪战射击"}, {"战争策略"}, {"卡牌对战"},
        {"音乐舞蹈"}, {"模拟经营"}, {"体育竞技"}, {"冒险解谜"}, {"成人游戏"}, {"steam移植"}
    };
    private static final String[][] APP_CATEGORIES = {
        {"xposed"}, {"上传下载"}, {"办公开发"}, {"压缩解压"}, {"图像影音"}, {"照相摄像"},
        {"手机阅读"}, {"教育教学"}, {"生活相关"}, {"系统相关"}, {"社交娱乐"}, {"美化软件"},
        {"设计开发"}, {"安卓桌面"}, {"应用市场"}, {"编程调试"}, {"浏览器"}, {"手机游戏"}
    };

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private volatile boolean schemaReady;
    private volatile String ghxiCookieCache;
    private volatile long ghxiCookieCacheAt;

    public void ensureSchema()
    {
        if (schemaReady)
        {
            return;
        }
        synchronized (this)
        {
            if (schemaReady)
            {
                return;
            }
            jdbcTemplate.execute("create table if not exists gk_app_category ("
                + "category_id bigint primary key auto_increment,"
                + "parent_id bigint null,"
                + "category_name varchar(80) not null,"
                + "content_type varchar(20) not null default 'mobile_game',"
                + "sort_order int not null default 0,"
                + "status char(1) not null default '0',"
                + "create_by varchar(64) default '',"
                + "create_time datetime,"
                + "update_by varchar(64) default '',"
                + "update_time datetime,"
                + "remark varchar(500) default '',"
                + "unique key uk_gk_app_category_type_name (content_type, category_name),"
                + "key idx_gk_app_category_status (status),"
                + "key idx_gk_app_category_parent (parent_id)"
                + ")");
            jdbcTemplate.execute("create table if not exists gk_app_content ("
                + "content_id bigint primary key auto_increment,"
                + "content_name varchar(160) not null,"
                + "sub_name varchar(160) default '',"
                + "content_type varchar(20) not null default 'mobile_game',"
                + "category_id bigint null,"
                + "category_name varchar(80) default '',"
                + "summary varchar(500) default '',"
                + "description text,"
                + "icon_url varchar(500) default '',"
                + "cover_url varchar(500) default '',"
                + "screenshot_urls_text text,"
                + "tag_text varchar(500) default '',"
                + "version_name varchar(80) default '',"
                + "file_size_text varchar(80) default '',"
                + "package_name varchar(160) default '',"
                + "apk_download_url longtext,"
                + "download_provider varchar(80) default '',"
                + "source_site varchar(40) default '',"
                + "source_url varchar(1000) default '',"
                + "score_value decimal(4,1) default 0,"
                + "source_like_count bigint not null default 0,"
                + "source_heat_count bigint not null default 0,"
                + "publish_status varchar(20) not null default 'draft',"
                + "recommend_status char(1) not null default '0',"
                + "sort_order int not null default 0,"
                + "create_by varchar(64) default '',"
                + "create_time datetime,"
                + "update_by varchar(64) default '',"
                + "update_time datetime,"
                + "remark varchar(500) default '',"
                + "unique key uk_gk_app_content_source (source_url(255)),"
                + "key idx_gk_app_content_category (category_id),"
                + "key idx_gk_app_content_publish (publish_status),"
                + "key idx_gk_app_content_type (content_type)"
                + ")");
            jdbcTemplate.execute("create table if not exists gk_app_content_stat ("
                + "content_id bigint primary key,"
                + "view_count bigint not null default 0,"
                + "download_count bigint not null default 0,"
                + "favorite_count bigint not null default 0,"
                + "search_count bigint not null default 0,"
                + "last_view_at datetime null,"
                + "last_download_at datetime null,"
                + "last_search_at datetime null,"
                + "create_time datetime,"
                + "update_time datetime"
                + ")");
            jdbcTemplate.execute("create table if not exists gk_app_content_favorite ("
                + "favorite_id bigint primary key auto_increment,"
                + "user_id bigint not null,"
                + "content_id bigint not null,"
                + "create_time datetime,"
                + "unique key uk_gk_app_content_favorite_user_content (user_id, content_id),"
                + "key idx_gk_app_content_favorite_content (content_id)"
                + ")");
            jdbcTemplate.execute("create table if not exists gk_app_scrape_task ("
                + "task_id bigint primary key auto_increment,"
                + "source_key varchar(40) not null default '',"
                + "list_page_url varchar(1000) default '',"
                + "page_no int not null default 1,"
                + "task_status varchar(20) not null default 'running',"
                + "total_count int not null default 0,"
                + "success_count int not null default 0,"
                + "draft_count int not null default 0,"
                + "failed_count int not null default 0,"
                + "failure_summary varchar(500) default '',"
                + "create_by varchar(64) default '',"
                + "create_time datetime,"
                + "update_time datetime,"
                + "key idx_gk_app_scrape_task_time (create_time),"
                + "key idx_gk_app_scrape_task_source (source_key)"
                + ")");
            jdbcTemplate.execute("create table if not exists gk_app_scrape_task_item ("
                + "item_id bigint primary key auto_increment,"
                + "task_id bigint not null,"
                + "content_name varchar(160) default '',"
                + "source_url varchar(1000) default '',"
                + "item_status varchar(20) not null default 'draft',"
                + "failure_reason varchar(500) default '',"
                + "apk_download_url longtext,"
                + "create_time datetime,"
                + "key idx_gk_app_scrape_task_item_task (task_id),"
                + "key idx_gk_app_scrape_task_item_status (item_status)"
                + ")");
            ensureRankMessageTable();
            ensureRemoteBannerTable();
            ensureAppBannerTable();
            ensureColumn("gk_app_content", "source_like_count", "bigint not null default 0");
            ensureColumn("gk_app_content", "source_heat_count", "bigint not null default 0");
            ensureColumnDefinition("gk_app_content", "apk_download_url", "longtext");
            ensureColumnDefinition("gk_app_scrape_task_item", "apk_download_url", "longtext");
            ensureColumn("gk_app_content_stat", "search_count", "bigint not null default 0");
            ensureColumn("gk_app_content_stat", "last_search_at", "datetime null");
            resetStaleScrapeTasks();
            seedDefaultCategories();
            markAppBannerManualMode();
            ensureAppContentMenus();
            ensureGhxiCookieConfig();
            schemaReady = true;
        }
    }

    private void ensureColumn(String tableName, String columnName, String definition)
    {
        Integer count = jdbcTemplate.queryForObject(
            "select count(1) from information_schema.columns where table_schema = database() and table_name = ? and column_name = ?",
            Integer.class, tableName, columnName);
        if (count == null || count.intValue() == 0)
        {
            jdbcTemplate.execute("alter table " + tableName + " add column " + columnName + " " + definition);
        }
    }

    private void ensureColumnDefinition(String tableName, String columnName, String definition)
    {
        ensureColumn(tableName, columnName, definition);
        jdbcTemplate.execute("alter table " + tableName + " modify column " + columnName + " " + definition);
    }

    private void resetStaleScrapeTasks()
    {
        jdbcTemplate.update("update gk_app_scrape_task set task_status = 'failed', failed_count = case when failed_count > 0 then failed_count else 1 end, failure_summary = '采集任务异常中断，已自动收尾；请重新采集并查看明细。', update_time = now() where task_status = 'running' and update_time < date_sub(now(), interval 15 minute)");
    }

    public List<Map<String, Object>> listCategories(Map<String, ?> query)
    {
        ensureSchema();
        List<Object> args = new ArrayList<Object>();
        StringBuilder sql = new StringBuilder("select * from gk_app_category where 1=1");
        String name = value(query, "categoryName");
        String type = value(query, "contentType");
        String status = value(query, "status");
        if (StringUtils.isNotBlank(name))
        {
            sql.append(" and category_name like ?");
            args.add("%" + name + "%");
        }
        if (StringUtils.isNotBlank(type))
        {
            sql.append(" and content_type = ?");
            args.add(type);
        }
        if (StringUtils.isNotBlank(status))
        {
            sql.append(" and status = ?");
            args.add(status);
        }
        sql.append(" order by content_type asc, sort_order asc, category_id asc");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public Map<String, Object> getCategory(Long categoryId)
    {
        ensureSchema();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select * from gk_app_category where category_id = ?", categoryId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public int saveCategory(Map<String, ?> form, String loginName)
    {
        ensureSchema();
        Long id = longValue(form.get("categoryId"));
        String type = StringUtils.defaultIfBlank(value(form, "contentType"), "mobile_game");
        String name = value(form, "categoryName");
        if (StringUtils.isBlank(name))
        {
            throw new IllegalArgumentException("Category name is required.");
        }
        Long parentId = longValue(form.get("parentId"));
        Integer sortOrder = intValue(form.get("sortOrder"), 0);
        String status = StringUtils.defaultIfBlank(value(form, "status"), "0");
        String remark = value(form, "remark");
        if (id == null)
        {
            return jdbcTemplate.update("insert into gk_app_category (parent_id, category_name, content_type, sort_order, status, create_by, create_time, update_by, update_time, remark) values (?, ?, ?, ?, ?, ?, now(), ?, now(), ?)",
                parentId, name, type, sortOrder, status, loginName, loginName, remark);
        }
        return jdbcTemplate.update("update gk_app_category set parent_id = ?, category_name = ?, content_type = ?, sort_order = ?, status = ?, update_by = ?, update_time = now(), remark = ? where category_id = ?",
            parentId, name, type, sortOrder, status, loginName, remark, id);
    }

    public int deleteCategories(String ids)
    {
        ensureSchema();
        List<Long> idList = parseIds(ids);
        int rows = 0;
        for (Long id : idList)
        {
            rows += jdbcTemplate.update("delete from gk_app_category where category_id = ?", id);
        }
        return rows;
    }

    public List<Map<String, Object>> listContents(Map<String, ?> query)
    {
        ensureSchema();
        List<Object> args = new ArrayList<Object>();
        StringBuilder sql = new StringBuilder("select c.*, coalesce(s.view_count,0) view_count, coalesce(s.download_count,0) download_count, coalesce(s.favorite_count,0) favorite_count from gk_app_content c left join gk_app_content_stat s on s.content_id = c.content_id where 1=1");
        String name = value(query, "contentName");
        String type = value(query, "contentType");
        String status = value(query, "publishStatus");
        String sourceSite = value(query, "sourceSite");
        if (StringUtils.isNotBlank(name))
        {
            sql.append(" and c.content_name like ?");
            args.add("%" + name + "%");
        }
        if (StringUtils.isNotBlank(type))
        {
            sql.append(" and c.content_type = ?");
            args.add(type);
        }
        if (StringUtils.isNotBlank(status))
        {
            sql.append(" and c.publish_status = ?");
            args.add(status);
        }
        if (StringUtils.isNotBlank(sourceSite))
        {
            sql.append(" and c.source_site = ?");
            args.add(sourceSite);
        }
        sql.append(" order by c.sort_order asc, c.content_id desc");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public Map<String, Object> getContent(Long contentId)
    {
        ensureSchema();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select c.*, coalesce(s.view_count,0) view_count, coalesce(s.download_count,0) download_count, coalesce(s.favorite_count,0) favorite_count from gk_app_content c left join gk_app_content_stat s on s.content_id = c.content_id where c.content_id = ?", contentId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public int saveContent(Map<String, ?> form, String loginName)
    {
        ensureSchema();
        Long id = longValue(form.get("contentId"));
        String name = value(form, "contentName");
        if (StringUtils.isBlank(name))
        {
            throw new IllegalArgumentException("Content name is required.");
        }
        Long categoryId = longValue(form.get("categoryId"));
        String categoryName = resolveCategoryName(categoryId, value(form, "categoryName"));
        String type = StringUtils.defaultIfBlank(value(form, "contentType"), "mobile_game");
        String publishStatus = StringUtils.defaultIfBlank(value(form, "publishStatus"), "draft");
        Object[] args = new Object[] {
            name,
            value(form, "subName"),
            type,
            categoryId,
            categoryName,
            value(form, "summary"),
            value(form, "description"),
            value(form, "iconUrl"),
            value(form, "coverUrl"),
            value(form, "screenshotUrlsText"),
            value(form, "tagText"),
            value(form, "versionName"),
            value(form, "fileSizeText"),
            value(form, "packageName"),
            value(form, "apkDownloadUrl"),
            value(form, "downloadProvider"),
            value(form, "sourceSite"),
            blankToNull(value(form, "sourceUrl")),
            decimalText(form.get("scoreValue")),
            longValue(form.get("sourceLikeCount")) == null ? Long.valueOf(0L) : longValue(form.get("sourceLikeCount")),
            longValue(form.get("sourceHeatCount")) == null ? Long.valueOf(0L) : longValue(form.get("sourceHeatCount")),
            publishStatus,
            StringUtils.defaultIfBlank(value(form, "recommendStatus"), "0"),
            intValue(form.get("sortOrder"), 0),
            value(form, "remark")
        };
        if (id == null)
        {
            return jdbcTemplate.update("insert into gk_app_content (content_name, sub_name, content_type, category_id, category_name, summary, description, icon_url, cover_url, screenshot_urls_text, tag_text, version_name, file_size_text, package_name, apk_download_url, download_provider, source_site, source_url, score_value, source_like_count, source_heat_count, publish_status, recommend_status, sort_order, remark, create_by, create_time, update_by, update_time) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now(), ?, now())",
                appendAuditArgs(args, loginName, loginName));
        }
        Object[] updateArgs = appendId(args, loginName, id);
        return jdbcTemplate.update("update gk_app_content set content_name=?, sub_name=?, content_type=?, category_id=?, category_name=?, summary=?, description=?, icon_url=?, cover_url=?, screenshot_urls_text=?, tag_text=?, version_name=?, file_size_text=?, package_name=?, apk_download_url=?, download_provider=?, source_site=?, source_url=?, score_value=?, source_like_count=?, source_heat_count=?, publish_status=?, recommend_status=?, sort_order=?, remark=?, update_by=?, update_time=now() where content_id=?",
            updateArgs);
    }

    public int deleteContents(String ids)
    {
        ensureSchema();
        List<Long> idList = parseIds(ids);
        int rows = 0;
        for (Long id : idList)
        {
            jdbcTemplate.update("delete from gk_app_content_stat where content_id = ?", id);
            rows += jdbcTemplate.update("delete from gk_app_content where content_id = ?", id);
        }
        return rows;
    }

    public List<Map<String, Object>> listPublishedContentOptions()
    {
        ensureSchema();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select content_id, content_name, category_name from gk_app_content where publish_status = 'published' order by sort_order asc, content_id desc limit 300");
        List<Map<String, Object>> options = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows)
        {
            Map<String, Object> option = new LinkedHashMap<String, Object>();
            option.put("gameId", row.get("content_id"));
            option.put("gameName", firstNonBlank(string(row.get("content_name")), "APP内容"));
            option.put("categoryName", string(row.get("category_name")));
            options.add(option);
        }
        return options;
    }

    public List<Map<String, Object>> listAppBanners(Map<String, ?> query)
    {
        ensureSchema();
        List<Object> args = new ArrayList<Object>();
        StringBuilder sql = new StringBuilder("select b.*, c.content_name linked_content_name, c.cover_url linked_cover_url, c.icon_url linked_icon_url, c.category_name linked_category_name "
            + "from gk_app_banner b left join gk_app_content c on c.content_id = b.linked_content_id where 1=1");
        String title = value(query, "bannerTitle");
        String status = value(query, "status");
        if (StringUtils.isNotBlank(title))
        {
            sql.append(" and b.banner_title like ?");
            args.add("%" + title + "%");
        }
        if (StringUtils.isNotBlank(status))
        {
            sql.append(" and b.status = ?");
            args.add(status);
        }
        sql.append(" order by case when b.linked_content_id is null then 1 else 0 end, b.sort_order asc, b.banner_id desc");
        return toAppBannerRows(jdbcTemplate.queryForList(sql.toString(), args.toArray()));
    }

    public Map<String, Object> getAppBanner(Long bannerId)
    {
        ensureSchema();
        if (bannerId == null)
        {
            return null;
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select b.*, c.content_name linked_content_name, c.cover_url linked_cover_url, c.icon_url linked_icon_url, c.category_name linked_category_name "
                + "from gk_app_banner b left join gk_app_content c on c.content_id = b.linked_content_id where b.banner_id = ?",
            bannerId);
        return rows.isEmpty() ? null : toAppBannerRow(rows.get(0));
    }

    public Map<String, Object> emptyAppBanner(Long bannerId)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("bannerId", bannerId);
        item.put("bannerTitle", "");
        item.put("bannerLabel", "");
        item.put("bannerSummary", "");
        item.put("imageUrl", "");
        item.put("imageSourceType", "remote");
        item.put("targetUrl", "");
        item.put("buttonText", "");
        item.put("themeName", "primary");
        item.put("sourceType", "custom");
        item.put("linkedGameId", null);
        item.put("linkedContentName", "");
        item.put("activeFrom", null);
        item.put("activeTo", null);
        item.put("status", "0");
        item.put("sortOrder", Integer.valueOf(0));
        item.put("remark", "");
        return item;
    }

    public int saveAppBanner(Map<String, ?> form, String loginName)
    {
        ensureSchema();
        Long id = longValue(form.get("bannerId"));
        String title = value(form, "bannerTitle");
        if (StringUtils.isBlank(title))
        {
            throw new IllegalArgumentException("Banner title is required.");
        }
        Object[] args = new Object[] {
            title,
            value(form, "bannerLabel"),
            value(form, "bannerSummary"),
            value(form, "imageUrl"),
            StringUtils.defaultIfBlank(value(form, "imageSourceType"), "remote"),
            value(form, "targetUrl"),
            StringUtils.defaultIfBlank(value(form, "buttonText"), "查看详情"),
            StringUtils.defaultIfBlank(value(form, "themeName"), "primary"),
            StringUtils.defaultIfBlank(value(form, "sourceType"), longValue(form.get("linkedGameId")) == null ? "custom" : "content"),
            longValue(form.get("linkedGameId")),
            blankToNull(value(form, "activeFrom")),
            blankToNull(value(form, "activeTo")),
            StringUtils.defaultIfBlank(value(form, "status"), "0"),
            intValue(form.get("sortOrder"), 0),
            value(form, "remark")
        };
        int rows;
        if (id == null)
        {
            rows = jdbcTemplate.update("insert into gk_app_banner (banner_title, banner_label, banner_summary, image_url, image_source_type, target_url, button_text, theme_name, source_type, linked_content_id, active_from, active_to, status, sort_order, remark, create_by, create_time, update_by, update_time) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now(), ?, now())",
                appendAuditArgs(args, loginName, loginName));
        }
        else
        {
            rows = jdbcTemplate.update("update gk_app_banner set banner_title=?, banner_label=?, banner_summary=?, image_url=?, image_source_type=?, target_url=?, button_text=?, theme_name=?, source_type=?, linked_content_id=?, active_from=?, active_to=?, status=?, sort_order=?, remark=?, update_by=?, update_time=now() where banner_id=?",
                appendId(args, loginName, id));
        }
        markAppBannerManualMode();
        return rows;
    }

    public int deleteAppBanners(String ids)
    {
        ensureSchema();
        List<Long> idList = parseIds(ids);
        int rows = 0;
        for (Long id : idList)
        {
            rows += jdbcTemplate.update("delete from gk_app_banner where banner_id = ?", id);
        }
        if (rows > 0)
        {
            markAppBannerManualMode();
        }
        return rows;
    }

    public List<Map<String, Object>> previewSource(String sourceKey, String listPageUrl, Integer pageNo)
    {
        ensureSchema();
        String normalizedSource = StringUtils.defaultIfBlank(sourceKey, detectSourceKey(listPageUrl));
        String url = normalizeListUrl(normalizedSource, listPageUrl, pageNo);
        String html = fetchText(url);
        if ("wankr".equals(normalizedSource))
        {
            return parseWankrList(html, url);
        }
        if ("doyo".equals(normalizedSource))
        {
            return parseDoyoList(html, url);
        }
        if ("ghxi".equals(normalizedSource))
        {
            return parseGhxiList(html, url);
        }
        return parse87gList(html, url);
    }

    public List<Map<String, Object>> previewSourceRange(String sourceKey, String listPageUrl, Integer startPageNo, Integer endPageNo)
    {
        ensureSchema();
        int start = startPageNo == null || startPageNo.intValue() <= 0 ? 1 : startPageNo.intValue();
        int end = endPageNo == null || endPageNo.intValue() <= 0 ? start : endPageNo.intValue();
        if (end < start)
        {
            int temp = start;
            start = end;
            end = temp;
        }
        if (end - start > 99)
        {
            throw new IllegalArgumentException("Page range is too large. Please preview at most 100 pages each time.");
        }
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (int page = start; page <= end; page++)
        {
            List<Map<String, Object>> pageItems = previewSource(sourceKey, listPageUrl, Integer.valueOf(page));
            for (Map<String, Object> item : pageItems)
            {
                item.put("pageNo", Integer.valueOf(page));
                result.add(item);
            }
        }
        return result;
    }

    public Map<String, Object> importSource(String sourceKey, String listPageUrl, Integer pageNo, String loginName)
    {
        ensureSchema();
        String normalizedSource = StringUtils.defaultIfBlank(sourceKey, detectSourceKey(listPageUrl));
        String normalizedUrl = normalizeListUrl(normalizedSource, listPageUrl, pageNo);
        Long taskId = createScrapeTask(normalizedSource, normalizedUrl, pageNo, loginName);
        List<Map<String, Object>> preview;
        try
        {
            preview = previewSource(normalizedSource, listPageUrl, pageNo);
        }
        catch (RuntimeException ex)
        {
            failScrapeTask(taskId, "列表页采集失败：" + StringUtils.abbreviate(ex.getMessage(), 420));
            throw ex;
        }
        int inserted = 0;
        int updated = 0;
        int draft = 0;
        int failed = 0;
        for (Map<String, Object> item : preview)
        {
            try
            {
            enrichFromDetail(item);
            validateApkDownloadUrl(item);
            boolean ghxiSource = "ghxi".equals(string(item.get("sourceSite")));
            if (ghxiSource || "mobile_app".equals(string(item.get("contentType"))))
            {
                applyAccurateAppCategory(item);
            }
            else
            {
                applyAccurateCategory(item);
            }
            boolean invalid = "mobile_app".equals(string(item.get("contentType")))
                ? isBlockedMobileAppItem(string(item.get("contentName")), string(item.get("categoryName")) + " " + string(item.get("tagText")))
                : isBlockedMobileItem(string(item.get("contentName")), string(item.get("categoryName")) + " " + string(item.get("tagText")));
            boolean doyoSource = "doyo".equals(string(item.get("sourceSite")));
            boolean directDownloadReady = "1".equals(string(item.get("directDownloadReady")));
            String status = StringUtils.isNotBlank(string(item.get("apkDownloadUrl"))) && (!ghxiSource || directDownloadReady) && !invalid ? "published" : "draft";
            item.put("publishStatus", status);
            item.put("recommendStatus", "0");
            item.put("sortOrder", Integer.valueOf(0));
            if (invalid)
            {
                item.put("remark", "命中无效条目过滤规则，已留草稿待人工审核。");
            }
            if (doyoSource && "published".equals(status))
            {
                item.put("remark", "Doyo来源已解析到安卓直链，已自动发布。");
            }
            if (ghxiSource && "draft".equals(status) && StringUtils.isBlank(string(item.get("remark"))))
            {
                item.put("remark", "果核未返回可直接下载的APK直链，请检查后台GHXi登录Cookie/账号额度；公开网盘链接已记录在采集明细中。");
            }
            if ("draft".equals(status) && StringUtils.isBlank(string(item.get("remark"))))
            {
                item.put("remark", "采集到详情但未解析到可用安卓下载地址，请人工补链后发布。");
            }
            if ("draft".equals(status))
            {
                failed++;
            }
            Long existingId = findIdBySourceUrl(string(item.get("sourceUrl")));
            if (existingId != null)
            {
                item.put("contentId", existingId);
            }
            saveContent(item, loginName);
            if (existingId != null)
            {
                updated++;
            }
            else
            {
                inserted++;
            }
            if ("draft".equals(status))
            {
                draft++;
            }
            recordScrapeTaskItem(taskId, item, status);
            }
            catch (Exception ex)
            {
                failed++;
                item.put("publishStatus", "failed");
                item.put("remark", "Import failed: " + StringUtils.abbreviate(ex.getMessage(), 450));
                try
                {
                    recordScrapeTaskItem(taskId, item, "failed");
                }
                catch (Exception ignored)
                {
                }
            }
        }
        updateScrapeTask(taskId, preview.size(), inserted + updated - draft, draft, failed);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("task_id", taskId);
        result.put("total", preview.size());
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("draft", draft);
        result.put("failed", failed);
        result.put("items", preview);
        return result;
    }

    public Map<String, Object> importSourceRange(String sourceKey, String listPageUrl, Integer startPageNo, Integer endPageNo, String loginName)
    {
        ensureSchema();
        int start = startPageNo == null || startPageNo.intValue() <= 0 ? 1 : startPageNo.intValue();
        int end = endPageNo == null || endPageNo.intValue() <= 0 ? start : endPageNo.intValue();
        if (end < start)
        {
            int temp = start;
            start = end;
            end = temp;
        }
        if (end - start > 99)
        {
            throw new IllegalArgumentException("Page range is too large. Please import at most 100 pages each time.");
        }
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        List<Map<String, Object>> pageResults = new ArrayList<Map<String, Object>>();
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
        List<Long> taskIds = new ArrayList<Long>();
        int total = 0;
        int inserted = 0;
        int updated = 0;
        int draft = 0;
        int failed = 0;
        for (int page = start; page <= end; page++)
        {
            Map<String, Object> pageResult;
            try
            {
                pageResult = importSource(sourceKey, listPageUrl, Integer.valueOf(page), loginName);
            }
            catch (RuntimeException ex)
            {
                pageResult = new LinkedHashMap<String, Object>();
                pageResult.put("page_no", Integer.valueOf(page));
                pageResult.put("total", Integer.valueOf(0));
                pageResult.put("inserted", Integer.valueOf(0));
                pageResult.put("updated", Integer.valueOf(0));
                pageResult.put("draft", Integer.valueOf(0));
                pageResult.put("failed", Integer.valueOf(1));
                pageResult.put("error", StringUtils.abbreviate(ex.getMessage(), 450));
                pageResult.put("items", Collections.emptyList());
            }
            pageResult.put("page_no", Integer.valueOf(page));
            pageResults.add(pageResult);
            Long taskId = longValue(pageResult.get("task_id"));
            if (taskId != null)
            {
                taskIds.add(taskId);
            }
            total += intValue(pageResult.get("total"), 0).intValue();
            inserted += intValue(pageResult.get("inserted"), 0).intValue();
            updated += intValue(pageResult.get("updated"), 0).intValue();
            draft += intValue(pageResult.get("draft"), 0).intValue();
            failed += intValue(pageResult.get("failed"), 0).intValue();
            Object pageItems = pageResult.get("items");
            if (pageItems instanceof List && items.size() < 300)
            {
                for (Object row : (List<?>) pageItems)
                {
                    if (row instanceof Map && items.size() < 300)
                    {
                        items.add((Map<String, Object>) row);
                    }
                }
            }
        }
        result.put("range_start", Integer.valueOf(start));
        result.put("range_end", Integer.valueOf(end));
        result.put("page_count", Integer.valueOf(end - start + 1));
        result.put("task_ids", taskIds);
        result.put("page_results", pageResults);
        result.put("total", Integer.valueOf(total));
        result.put("inserted", Integer.valueOf(inserted));
        result.put("updated", Integer.valueOf(updated));
        result.put("draft", Integer.valueOf(draft));
        result.put("failed", Integer.valueOf(failed));
        result.put("items", items);
        return result;
    }

    public List<Map<String, Object>> listScrapeTasks(Map<String, ?> query)
    {
        ensureSchema();
        List<Object> args = new ArrayList<Object>();
        StringBuilder sql = new StringBuilder("select * from gk_app_scrape_task where 1=1");
        String source = value(query, "sourceKey");
        String status = value(query, "taskStatus");
        if (StringUtils.isNotBlank(source))
        {
            sql.append(" and source_key = ?");
            args.add(source);
        }
        if (StringUtils.isNotBlank(status))
        {
            sql.append(" and task_status = ?");
            args.add(status);
        }
        sql.append(" order by task_id desc");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> listScrapeTaskItems(Long taskId)
    {
        ensureSchema();
        if (taskId == null)
        {
            return Collections.emptyList();
        }
        return jdbcTemplate.queryForList("select * from gk_app_scrape_task_item where task_id = ? order by item_id asc", taskId);
    }

    public Map<String, Object> getGhxiAuthConfig()
    {
        ensureSchema();
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("username", readConfigValue("gk.app.scrape.ghxi.username"));
        result.put("cookieConfigured", StringUtils.isNotBlank(readConfigValue("gk.app.scrape.ghxi.cookie")) ? "1" : "0");
        result.put("passwordConfigured", StringUtils.isNotBlank(readConfigValue("gk.app.scrape.ghxi.password")) ? "1" : "0");
        return result;
    }

    public int saveGhxiAuthConfig(Map<String, ?> form, String loginName)
    {
        ensureSchema();
        int rows = 0;
        rows += updateConfigValue("gk.app.scrape.ghxi.cookie", value(form, "cookie"), loginName);
        rows += updateConfigValue("gk.app.scrape.ghxi.username", value(form, "username"), loginName);
        if (StringUtils.isNotBlank(value(form, "password")))
        {
            rows += updateConfigValue("gk.app.scrape.ghxi.password", value(form, "password"), loginName);
        }
        ghxiCookieCache = null;
        ghxiCookieCacheAt = 0L;
        return rows;
    }

    public Map<String, Object> buildHomeFeed()
    {
        ensureSchema();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select c.*, coalesce(s.view_count,0) view_count, coalesce(s.download_count,0) download_count, coalesce(s.favorite_count,0) favorite_count from gk_app_content c left join gk_app_content_stat s on s.content_id = c.content_id where c.publish_status = 'published' order by coalesce(c.update_time,c.create_time) desc, c.content_id desc limit 36");
        List<Map<String, Object>> categories = listPublicCategories();
        List<Map<String, Object>> cards = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows)
        {
            cards.add(toAppCard(row));
        }
        List<Map<String, Object>> popularCards = selectPublicCards("view_count", 8);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("categories", categoryNames(categories));
        result.put("category_cards", categories);
        result.put("hero_slides", buildAppHeroSlides());
        result.put("popular_ranks", popularCards);
        result.put("popular_rank_groups", buildGroupedCards(popularCards));
        result.put("featured_game", cards.isEmpty() ? null : cards.get(0));
        result.put("recommendation_list", cards);
        result.put("latest_releases", cards.subList(0, Math.min(12, cards.size())));
        result.put("recommendation_groups", buildGroupedCards(cards.subList(0, Math.min(30, cards.size()))));
        return result;
    }

    public Map<String, Object> buildMessages()
    {
        return buildMessages(Integer.valueOf(1), Integer.valueOf(5));
    }

    public Map<String, Object> buildMessages(Integer page, Integer pageSize)
    {
        ensureSchema();
        int normalizedPage = page == null || page.intValue() < 1 ? 1 : page.intValue();
        int normalizedPageSize = pageSize == null || pageSize.intValue() < 1 ? 5 : Math.min(pageSize.intValue(), 20);
        int total = countMessageItems();
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("items", buildMessageItems(normalizedPageSize, (normalizedPage - 1) * normalizedPageSize));
        result.put("page", normalizedPage);
        result.put("page_size", normalizedPageSize);
        result.put("total", total);
        result.put("total_pages", Math.max(1, (total + normalizedPageSize - 1) / normalizedPageSize));
        result.put("has_next", normalizedPage * normalizedPageSize < total);
        result.put("has_prev", normalizedPage > 1);
        result.put("quick_topics", buildMessageTopics());
        return result;
    }

    public Map<String, Object> submitMessage(Map<String, Object> payload)
    {
        ensureSchema();
        String title = StringUtils.substring(StringUtils.trimToEmpty(value(payload, "title")), 0, 24);
        String content = StringUtils.substring(StringUtils.trimToEmpty(value(payload, "content")), 0, 180);
        String author = StringUtils.substring(StringUtils.trimToEmpty(value(payload, "author")), 0, 24);
        if (StringUtils.isBlank(title) || StringUtils.isBlank(content))
        {
            throw new IllegalArgumentException("请填写完整的留言内容");
        }
        String messageId = "app-" + System.currentTimeMillis();
        String displayAuthor = StringUtils.defaultIfBlank(author, "果壳玩家");
        jdbcTemplate.update("insert into " + TABLE_H5_RANK_MESSAGES
                + " (id, title, content, author, reply, reply_author, enabled, created_at, reply_at, update_by, update_time)"
                + " values (?, ?, ?, ?, '', '果壳运营', 1, now(), null, 'app-api', now())",
            messageId, title, content, displayAuthor);
        Map<String, Object> created = new LinkedHashMap<String, Object>();
        created.put("id", messageId);
        created.put("title", title);
        created.put("content", content);
        created.put("author", displayAuthor);
        created.put("time", "刚刚");
        created.put("reply", "");
        created.put("reply_author", "果壳运营");
        created.put("reply_time", "");
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("detail", "留言已提交");
        result.put("created", created);
        result.put("items", buildMessageItems(5, 0));
        return result;
    }

    public Map<String, Object> buildRankOverview()
    {
        ensureSchema();
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        List<String> tabs = new ArrayList<String>();
        tabs.add("精选游戏");
        tabs.add("实用软件");
        result.put("tabs", tabs);
        List<Map<String, Object>> payloads = new ArrayList<Map<String, Object>>();
        payloads.add(buildCategoryPayload("精选游戏", "mobile_game"));
        payloads.add(buildCategoryPayload("实用软件", "mobile_app"));
        result.put("category_payloads", payloads);
        if (!payloads.isEmpty())
        {
            result.put("categories", payloads.get(0).get("categories"));
            result.put("items", payloads.get(0).get("items"));
            result.put("groups", payloads.get(0).get("groups"));
        }
        return result;
    }

    public Map<String, Object> buildHotList()
    {
        ensureSchema();
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        List<Map<String, Object>> cards = selectPublicCards("view_count", 36);
        result.put("scenes", buildGroupedCards(cards));
        result.put("items", cards);
        return result;
    }

    public Map<String, Object> buildSearchDiscovery()
    {
        ensureSchema();
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        List<Map<String, Object>> categories = listPublicCategories();
        List<Map<String, Object>> trendingCards = selectSearchTrendingCards(5);
        result.put("hot_keywords", categoryNames(categories));
        result.put("trending_list", trendingCards);
        result.put("category_cards", categories.subList(0, Math.min(6, categories.size())));
        result.put("discover_list", Collections.emptyList());
        result.put("recommendations", trendingCards);
        return result;
    }

    public Map<String, Object> buildSearchResults(String keyword)
    {
        ensureSchema();
        List<Object> args = new ArrayList<Object>();
        String normalizedKeyword = StringUtils.trimToEmpty(keyword);
        StringBuilder sql = new StringBuilder("select c.*, coalesce(s.view_count,0) view_count, coalesce(s.download_count,0) download_count, coalesce(s.favorite_count,0) favorite_count, coalesce(s.search_count,0) search_count from gk_app_content c left join gk_app_content_stat s on s.content_id = c.content_id where c.publish_status = 'published'");
        if (StringUtils.isNotBlank(keyword))
        {
            sql.append(" and (c.content_name like ? or c.category_name like ? or c.tag_text like ? or c.summary like ? or c.description like ?)");
            String like = "%" + normalizedKeyword + "%";
            args.add(like);
            args.add(like);
            args.add(like);
            args.add(like);
            args.add(like);
            sql.append(" order by case when c.content_name = ? then 0 when c.content_name like ? then 1 when c.category_name like ? then 2 else 3 end, coalesce(s.search_count,0) desc, c.sort_order asc, c.content_id desc limit 60");
            args.add(normalizedKeyword);
            args.add(normalizedKeyword + "%");
            args.add(like);
        }
        else
        {
            sql.append(" order by coalesce(s.search_count,0) desc, c.sort_order asc, c.content_id desc limit 60");
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), args.toArray());
        if (StringUtils.isNotBlank(normalizedKeyword) && !rows.isEmpty())
        {
            recordSearchHit(longValue(rows.get(0).get("content_id")));
        }
        List<Map<String, Object>> cards = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows)
        {
            cards.add(toAppCard(row));
        }
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("keyword", keyword);
        result.put("results", cards);
        result.put("items", cards);
        return result;
    }

    public Map<String, Object> buildDetail(Long contentId)
    {
        return buildDetail(contentId, null);
    }

    public Map<String, Object> buildDetail(Long contentId, Long userId)
    {
        ensureSchema();
        Map<String, Object> row = getContent(contentId);
        if (row == null || !"published".equals(string(row.get("publish_status"))))
        {
            throw new IllegalArgumentException("App content not found.");
        }
        incrementStat(contentId, "view_count", "last_view_at");
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        Map<String, Object> detail = toAppDetail(row);
        detail.put("is_favorited", userId != null && isFavorited(userId, contentId));
        result.put("game", detail);
        return result;
    }

    public Map<String, Object> recordDownload(Long contentId)
    {
        ensureSchema();
        Map<String, Object> row = getContent(contentId);
        if (row == null)
        {
            throw new IllegalArgumentException("App content not found.");
        }
        incrementStat(contentId, "download_count", "last_download_at");
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("ok", Boolean.TRUE);
        result.put("content_id", contentId);
        result.put("download_url", string(row.get("apk_download_url")));
        return result;
    }

    public Map<String, Object> toggleFavorite(Long userId, Long contentId)
    {
        ensureSchema();
        if (userId == null)
        {
            throw new IllegalArgumentException("Authentication required.");
        }
        if (getContent(contentId) == null)
        {
            throw new IllegalArgumentException("App content not found.");
        }
        boolean active;
        if (isFavorited(userId, contentId))
        {
            jdbcTemplate.update("delete from gk_app_content_favorite where user_id = ? and content_id = ?", userId, contentId);
            active = false;
        }
        else
        {
            jdbcTemplate.update("insert ignore into gk_app_content_favorite (user_id, content_id, create_time) values (?, ?, now())", userId, contentId);
            active = true;
        }
        syncFavoriteCount(contentId);
        Integer favoriteCount = jdbcTemplate.queryForObject("select count(1) from gk_app_content_favorite where content_id = ?", Integer.class, contentId);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("active", Boolean.valueOf(active));
        result.put("content_id", contentId);
        result.put("favorite_count", favoriteCount == null ? Integer.valueOf(0) : favoriteCount);
        return result;
    }

    public String getDownloadUrl(Long contentId)
    {
        ensureSchema();
        Map<String, Object> row = getContent(contentId);
        return row == null ? "" : string(row.get("apk_download_url"));
    }

    public String refreshDownloadUrl(Long contentId)
    {
        ensureSchema();
        Map<String, Object> row = getContent(contentId);
        if (row == null)
        {
            return "";
        }
        String currentUrl = string(row.get("apk_download_url"));
        String sourceUrl = string(row.get("source_url"));
        String sourceSite = string(row.get("source_site"));
        if (StringUtils.isBlank(sourceUrl))
        {
            return currentUrl;
        }
        try
        {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("sourceSite", sourceSite);
            item.put("sourceUrl", sourceUrl);
            String detailHtml = fetchText(sourceUrl, sourceUrl, false);
            enrichBySourceDownloadApi(sourceSite, sourceUrl, detailHtml, item);
        String refreshedUrl = firstNonBlank(string(item.get("apkDownloadUrl")),
            firstNonBlank("87g".equals(sourceSite) ? extract87gApkDownloadUrl(detailHtml) : "",
                firstMatch(detailHtml, APK_PATTERN)));
            if (StringUtils.isBlank(refreshedUrl))
            {
                enrichCommonFields(detailHtml, sourceUrl, item);
                refreshedUrl = string(item.get("apkDownloadUrl"));
            }
            if (StringUtils.isBlank(refreshedUrl))
            {
                return currentUrl;
        }
        refreshedUrl = absoluteUrl(sourceUrl, refreshedUrl);
        if ("ghxi".equals(sourceSite))
        {
            refreshedUrl = normalizeGhxiDirectPackageUrl(refreshedUrl, sourceUrl);
        }
        if (StringUtils.isBlank(refreshedUrl) || !isValidPackageUrl(refreshedUrl))
        {
            return currentUrl;
        }
        if (!StringUtils.equals(currentUrl, refreshedUrl))
        {
            jdbcTemplate.update("update gk_app_content set apk_download_url = ?, update_by = 'download-refresh', update_time = now() where content_id = ?",
                    refreshedUrl, contentId);
            }
            return refreshedUrl;
        }
        catch (Exception ignored)
        {
            return currentUrl;
        }
    }

    private void seedDefaultCategories()
    {
        List<String> allowed = new ArrayList<String>();
        seedCategoryGroup("mobile_game", GAME_CATEGORIES, allowed);
        seedCategoryGroup("mobile_app", APP_CATEGORIES, allowed);
        if (!allowed.isEmpty())
        {
            String placeholders = StringUtils.repeat("?,", allowed.size());
            placeholders = placeholders.substring(0, placeholders.length() - 1);
            jdbcTemplate.update("update gk_app_category set status = '1', update_by = 'system', update_time = now() where content_type in ('mobile_game', 'mobile_app') and category_name not in (" + placeholders + ")", allowed.toArray());
        }
    }

    private void ensureAppContentMenus()
    {
        try
        {
            jdbcTemplate.update("insert into sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark) "
                + "select 2230, 'APP内容池', 2000, 10, '#', '', 'M', '0', '1', '', 'fa fa-mobile', 'codex', now(), 'APP端手机游戏和手机软件独立管理' "
                + "where not exists (select 1 from sys_menu where menu_id = 2230)");
            jdbcTemplate.update("update sys_menu set menu_name = 'APP内容池', parent_id = 2000, url = '#', menu_type = 'M', visible = '0', icon = 'fa fa-mobile', order_num = 10 where menu_id = 2230");
            ensureAppMenu(2231L, "APP分类", 1, "/gk/appCategory", "gk:appCategory:view", "fa fa-tags");
            ensureAppMenu(2232L, "APP内容", 2, "/gk/appContent", "gk:appContent:view", "fa fa-android");
            ensureAppMenu(2235L, "APP轮播图", 3, "/gk/appBanner", "gk:appContent:view", "fa fa-picture-o");
            ensureAppMenu(2233L, "APP采集", 4, "/gk/appScrape", "gk:appScrape:view", "fa fa-cloud-download");
            ensureAppMenu(2234L, "采集记录", 5, "/gk/appScrape/tasks", "gk:appScrape:view", "fa fa-history");
            jdbcTemplate.update("insert ignore into sys_role_menu (role_id, menu_id) "
                + "select distinct role_id, 2235 from sys_role_menu where menu_id in (2230, 2232)");
        }
        catch (Exception ignored)
        {
        }
    }

    private void ensureGhxiCookieConfig()
    {
        try
        {
            jdbcTemplate.update("insert into sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark) "
                + "select 'APP采集-GHXI登录Cookie', 'gk.app.scrape.ghxi.cookie', '', 'N', 'codex', now(), '可选：填写你自己的果核剥壳登录Cookie，用于在账号权限和次数范围内抓取登录后可见内容。' "
                + "where not exists (select 1 from sys_config where config_key = 'gk.app.scrape.ghxi.cookie')");
            jdbcTemplate.update("insert into sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark) "
                + "select 'APP采集-GHXI账号', 'gk.app.scrape.ghxi.username', '', 'N', 'codex', now(), '可选：填写你自己的果核剥壳账号，用于自动登录后抓取已授权直链。' "
                + "where not exists (select 1 from sys_config where config_key = 'gk.app.scrape.ghxi.username')");
            jdbcTemplate.update("insert into sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark) "
                + "select 'APP采集-GHXI密码', 'gk.app.scrape.ghxi.password', '', 'N', 'codex', now(), '可选：填写你自己的果核剥壳密码，用于自动登录后抓取已授权直链。' "
                + "where not exists (select 1 from sys_config where config_key = 'gk.app.scrape.ghxi.password')");
        }
        catch (Exception ignored)
        {
        }
    }

    private void ensureAppMenu(Long menuId, String menuName, int orderNum, String url, String perms, String icon)
    {
        jdbcTemplate.update("insert into sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark) "
            + "select ?, ?, 2230, ?, ?, '', 'C', '0', '1', ?, ?, 'codex', now(), '' "
            + "where not exists (select 1 from sys_menu where menu_id = ?)",
            menuId, menuName, Integer.valueOf(orderNum), url, perms, icon, menuId);
        jdbcTemplate.update("update sys_menu set menu_name = ?, parent_id = 2230, order_num = ?, url = ?, menu_type = 'C', visible = '0', is_refresh = '1', perms = ?, icon = ? where menu_id = ?",
            menuName, Integer.valueOf(orderNum), url, perms, icon, menuId);
    }
    private void markAppBannerManualMode()
    {
        ensureAppBannerTable();
        if (!"1".equals(StringUtils.trimToEmpty(readConfigValue("gk.app.banner.seeded"))))
        {
            updateConfigValue("gk.app.banner.seeded", "1", "system");
        }
    }

    private void seedDefaultAppBanners()
    {
        markAppBannerManualMode();
    }

    private void seedCategoryGroup(String contentType, String[][] categories, List<String> allowed)
    {
        for (int i = 0; i < categories.length; i++)
        {
            String name = categories[i][0];
            allowed.add(name);
            Integer count = jdbcTemplate.queryForObject("select count(1) from gk_app_category where content_type = ? and category_name = ?", Integer.class, contentType, name);
            if (count == null || count.intValue() == 0)
            {
                jdbcTemplate.update("insert into gk_app_category (category_name, content_type, sort_order, status, create_by, create_time, update_by, update_time) values (?, ?, ?, '0', 'system', now(), 'system', now())",
                    name, contentType, Integer.valueOf((i + 1) * 10));
            }
            else
            {
                jdbcTemplate.update("update gk_app_category set sort_order = ?, status = '0', update_by = 'system', update_time = now() where content_type = ? and category_name = ?",
                    Integer.valueOf((i + 1) * 10), contentType, name);
            }
        }
    }

    private Long createScrapeTask(String sourceKey, String listPageUrl, Integer pageNo, String loginName)
    {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("insert into gk_app_scrape_task (source_key, list_page_url, page_no, task_status, create_by, create_time, update_time) values (?, ?, ?, 'running', ?, now(), now())", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, StringUtils.defaultString(sourceKey));
            ps.setString(2, StringUtils.defaultString(listPageUrl));
            ps.setInt(3, pageNo == null || pageNo.intValue() <= 0 ? 1 : pageNo.intValue());
            ps.setString(4, StringUtils.defaultString(loginName));
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().longValue();
    }

    private void updateScrapeTask(Long taskId, int total, int success, int draft, int failed)
    {
        if (taskId == null)
        {
            return;
        }
        int issueCount = Math.max(0, failed);
        int draftCount = Math.max(0, draft);
        int exceptionCount = Math.max(0, issueCount - draftCount);
        String status = issueCount > 0 && success == 0 ? "failed" : (issueCount > 0 ? "partial" : "success");
        String summary = issueCount > 0
            ? "已发布 " + Math.max(0, success) + " 条，草稿/待处理 " + draftCount + " 条，异常 " + exceptionCount + " 条；请打开明细查看具体原因。"
            : "全部导入并发布成功。";
        jdbcTemplate.update("update gk_app_scrape_task set task_status = ?, total_count = ?, success_count = ?, draft_count = ?, failed_count = ?, failure_summary = ?, update_time = now() where task_id = ?",
            status, Integer.valueOf(total), Integer.valueOf(Math.max(0, success)), Integer.valueOf(draft), Integer.valueOf(failed), summary, taskId);
    }

    private void failScrapeTask(Long taskId, String reason)
    {
        if (taskId == null)
        {
            return;
        }
        jdbcTemplate.update("update gk_app_scrape_task set task_status = 'failed', total_count = 0, success_count = 0, draft_count = 0, failed_count = 1, failure_summary = ?, update_time = now() where task_id = ?",
            StringUtils.abbreviate(firstNonBlank(reason, "采集任务失败，请查看来源站点或登录态。"), 500), taskId);
    }

    private void recordScrapeTaskItem(Long taskId, Map<String, Object> item, String status)
    {
        if (taskId == null)
        {
            return;
        }
        String reason = string(item.get("remark"));
        if ("published".equals(status))
        {
            reason = "";
        }
        else if (StringUtils.isNotBlank(string(item.get("publicDownloadUrlsText"))))
        {
            reason = StringUtils.abbreviate(firstNonBlank(reason, "未获取到APK直链") + "；公开网盘：" + string(item.get("publicDownloadUrlsText")).replace("\r", " ").replace("\n", " "), 500);
        }
        else if (StringUtils.isBlank(reason) && !"published".equals(status))
        {
            reason = "未获取到可直接下载的 APK 链接，已进入草稿待处理。";
        }
        jdbcTemplate.update("insert into gk_app_scrape_task_item (task_id, content_name, source_url, item_status, failure_reason, apk_download_url, create_time) values (?, ?, ?, ?, ?, ?, now())",
            taskId, string(item.get("contentName")), string(item.get("sourceUrl")), status, reason, string(item.get("apkDownloadUrl")));
    }

    private List<Map<String, Object>> parseWankrList(String html, String pageUrl)
    {
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
        String listBlock = sliceHtmlFromMarker(html, "class=\"softwareList\"", "<div class=\"page");
        if (StringUtils.isBlank(listBlock))
        {
            listBlock = html;
        }
        Pattern itemPattern = Pattern.compile("<li[^>]*>\\s*<a\\s+href=[\"']([^\"']+)[\"'][^>]*>[\\s\\S]*?<img\\s+src=[\"']([^\"']+)[\"'][^>]*alt=[\"']([^\"']*)[\"'][^>]*>[\\s\\S]*?<p>\\s*([^<]+?)\\s*</p>\\s*<p>\\s*<span>\\s*<span>\\s*([^<]+?)\\s*</span>\\s*</span>\\s*([^<]+?)\\s*</p>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
        Matcher matcher = itemPattern.matcher(listBlock);
        while (matcher.find() && items.size() < SCRAPE_LIMIT)
        {
            String detailUrl = absoluteUrl(pageUrl, matcher.group(1));
            String icon = absoluteUrl(pageUrl, matcher.group(2));
            String name = cleanHtml(firstNonBlank(matcher.group(4), matcher.group(3)));
            String size = normalizeDownloadSize(cleanHtml(matcher.group(5)));
            String category = cleanCategory(matcher.group(6));
            if (StringUtils.length(name) < 2 || isBlockedMobileItem(name, category))
            {
                continue;
            }
            items.add(buildScrapeItem("wankr", name, category, icon, detailUrl, size));
        }
        return dedupeItems(items);
    }

    private List<Map<String, Object>> parseDoyoList(String html, String pageUrl)
    {
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
        String listBlock = sliceHtmlFromMarker(html, "class=\"warehouse", "<div class=\"page");
        if (StringUtils.isBlank(listBlock))
        {
            listBlock = html;
        }
        Pattern itemPattern = Pattern.compile("<li[^>]*>\\s*<div>\\s*<a\\s+href=[\"']([^\"']+)[\"'][^>]*>\\s*<img\\s+src=[\"']([^\"']+)[\"'][^>]*alt=[\"']([^\"']*)[\"'][^>]*>\\s*</a>\\s*<a\\s+href=[\"'][^\"']+[\"'][^>]*class=[\"']name[\"'][^>]*>(.*?)</a>\\s*<p\\s+class=[\"']tag[\"']>(.*?)</p>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
        Matcher matcher = itemPattern.matcher(listBlock);
        while (matcher.find() && items.size() < SCRAPE_LIMIT)
        {
            String detailUrl = absoluteUrl(pageUrl, matcher.group(1));
            String icon = absoluteUrl(pageUrl, matcher.group(2));
            String name = cleanHtml(firstNonBlank(matcher.group(4), matcher.group(3)));
            String tags = cleanHtml(matcher.group(5));
            if (StringUtils.length(name) < 2 || isBlockedMobileItem(name, tags))
            {
                continue;
            }
            String category = pickCategoryFromTags(tags);
            Map<String, Object> item = buildScrapeItem("doyo", name, category, icon, detailUrl, "");
            item.put("tagText", normalizeTags(tags, category));
            String block = tags;
            if ("ghxi".equals(string(item.get("sourceSite"))))
            {
                item.put("sourceHeatCount", parseCountText(firstNonBlank(
                    firstRegexGroup(block, "title=[\"']阅读数[\"'][\\s\\S]*?</svg>\\s*([^<]+)</span>"),
                    firstRegexGroup(block, "class=[\"'][^\"']*\\bviews\\b[^\"']*[\"'][^>]*[\\s\\S]*?</svg>\\s*([^<]+)</span>"))));
                item.put("sourceLikeCount", parseCountText(firstNonBlank(
                    firstRegexGroup(block, "title=[\"']收藏数[\"'][\\s\\S]*?</svg>\\s*([^<]+)</span>"),
                    firstRegexGroup(block, "class=[\"'][^\"']*\\bstars\\b[^\"']*[\"'][^>]*[\\s\\S]*?</svg>\\s*([^<]+)</span>"))));
            }
            items.add(item);
        }
        return dedupeItems(items);
    }

    private List<Map<String, Object>> parse87gList(String html, String pageUrl)
    {
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
        String listBlock = sliceHtmlFromMarker(html, "<div class=\"hf-gl-box\"", "<div class=\"page");
        if (StringUtils.isBlank(listBlock))
        {
            listBlock = sliceHtmlFromMarker(html, "<div class=\"hf-gl\"", "<div class=\"page");
        }
        if (StringUtils.isBlank(listBlock))
        {
            listBlock = html;
        }
        Pattern itemPattern = Pattern.compile("<li[^>]*>\\s*<div\\s+class=[\"']tit[\"']>([\\s\\S]*?)<div\\s+class=[\"']txt[\"']>([\\s\\S]*?)</li>",
            Pattern.CASE_INSENSITIVE);
        Matcher matcher = itemPattern.matcher(listBlock);
        while (matcher.find() && items.size() < SCRAPE_LIMIT)
        {
            String block = matcher.group(0);
            String meta = cleanHtml(firstRegexGroup(block, "<div\\s+class=[\"']tit[\"']>([\\s\\S]*?)</div>"));
            String detailUrl = absoluteUrl(pageUrl, firstNonBlank(
                firstRegexGroup(block, "<a[^>]+href=[\"']([^\"']*/(?:youxi|az)/\\d+\\.html)[\"'][^>]*>\\s*<img"),
                firstRegexGroup(block, "<p>\\s*<a[^>]+href=[\"']([^\"']*/(?:youxi|az)/\\d+\\.html)[\"']")));
            if (StringUtils.isBlank(extract87gDetailId(detailUrl)))
            {
                continue;
            }
            String icon = absoluteUrl(pageUrl, firstRegexGroup(block, "<img\\s+src=[\"']([^\"']+)[\"']"));
            String name = cleanHtml(firstNonBlank(
                firstRegexGroup(block, "<p>\\s*<a[^>]*>(.*?)</a>"),
                firstRegexGroup(block, "<img[^>]+alt=[\"']([^\"']*)[\"']")));
            String size = firstMatch(meta, SIZE_PATTERN);
            String category = cleanCategory(meta.replace(size, ""));
            if (StringUtils.length(name) < 2 || isBlockedMobileItem(name, meta))
            {
                continue;
            }
            Map<String, Object> item = buildScrapeItem("87g", name, category, icon, detailUrl, size);
            String summary = cleanHtml(firstRegexGroup(block, "<div\\s+class=[\"']txt[\"']>[\\s\\S]*?<p>(.*?)</p>"));
            if (StringUtils.isNotBlank(summary))
            {
                item.put("summary", StringUtils.abbreviate(summary, 220));
                item.put("description", StringUtils.abbreviate(summary, 800));
            }
            Long zan = longValue(firstRegexGroup(block, "class=[\"']zan[\"'][^>]*>\\s*赞\\s*(\\d+)"));
            Long ruo = longValue(firstRegexGroup(block, "class=[\"']ruo[\"'][^>]*>\\s*弱\\s*(\\d+)"));
            if (zan != null)
            {
                item.put("sourceLikeCount", zan);
                item.put("sourceHeatCount", Long.valueOf(zan.longValue() + (ruo == null ? 0L : ruo.longValue())));
            }
            String updateTime = cleanHtml(firstRegexGroup(block, "<h4>(.*?)</h4>"));
            if (StringUtils.isNotBlank(updateTime))
            {
                item.put("remark", "源站更新时间：" + updateTime);
            }
            items.add(item);
        }
        return dedupeItems(items);
    }

    private List<Map<String, Object>> parseGhxiList(String html, String pageUrl)
    {
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
        String listBlock = "";
        Matcher loopMatcher = GHXI_POST_LOOP_PATTERN.matcher(StringUtils.defaultString(html));
        if (loopMatcher.find())
        {
            listBlock = loopMatcher.group(1);
        }
        if (StringUtils.isBlank(listBlock))
        {
            listBlock = sliceHtmlFromMarker(html, "class=\"post-loop", "<ul class=\"pagination");
        }
        if (StringUtils.isBlank(listBlock))
        {
            listBlock = sliceHtmlFromMarker(html, "class=\"main-list", "<aside");
        }
        if (StringUtils.isBlank(listBlock))
        {
            listBlock = html;
        }
        Matcher matcher = GHXI_LIST_ITEM_PATTERN.matcher(listBlock);
        while (matcher.find() && items.size() < SCRAPE_LIMIT)
        {
            String block = matcher.group(0);
            String detailUrl = absoluteUrl(pageUrl, firstNonBlank(
                firstRegexGroup(block, "item-img-inner[\"'][^>]*href=[\"']([^\"']+)"),
                firstRegexGroup(block, "item-title[\\s\\S]*?<a[^>]+href=[\"']([^\"']+)")));
            String icon = extractGhxiListIcon(block, pageUrl);
            String name = cleanGhxiTitle(firstNonBlank(
                firstRegexGroup(block, "item-title[\\s\\S]*?<a[^>]*>([\\s\\S]*?)</a>"),
                firstRegexGroup(block, "<img[^>]+alt=[\"']([^\"']*)[\"']")));
            String category = normalizeAppCategory(cleanHtml(firstRegexGroup(block, "<a[^>]+class=[\"'][^\"']*\\bitem-category\\b[^\"']*[\"'][^>]*>(.*?)</a>")));
            String summary = cleanHtml(firstRegexGroup(block, "item-excerpt[\\s\\S]*?<p>([\\s\\S]*?)</p>"));
            if (StringUtils.length(name) < 2 || isBlockedMobileAppItem(name, category + " " + summary))
            {
                continue;
            }
            Map<String, Object> item = buildAppScrapeItem("ghxi", name, category, icon, detailUrl, "");
            item.put("summary", StringUtils.abbreviate(summary, 220));
            item.put("description", StringUtils.abbreviate(summary, 900));
            String version = extractVersionName(name);
            if (StringUtils.isNotBlank(version))
            {
                item.put("versionName", version);
            }
            item.put("sourceHeatCount", parseCountText(firstRegexGroup(block, "title=[\"']阅读数[\"'][\\s\\S]*?</svg>\\s*([^<]+)</span>")));
            item.put("sourceLikeCount", parseCountText(firstRegexGroup(block, "title=[\"']收藏数[\"'][\\s\\S]*?</svg>\\s*([^<]+)</span>")));
            item.put("sourceHeatCount", parseCountText(firstNonBlank(
                firstRegexGroup(block, "title=[\"']阅读数[\"'][\\s\\S]*?</svg>\\s*([^<]+)</span>"),
                firstRegexGroup(block, "class=[\"'][^\"']*\\bviews\\b[^\"']*[\"'][^>]*[\\s\\S]*?</svg>\\s*([^<]+)</span>"))));
            item.put("sourceLikeCount", parseCountText(firstNonBlank(
                firstRegexGroup(block, "title=[\"']收藏数[\"'][\\s\\S]*?</svg>\\s*([^<]+)</span>"),
                firstRegexGroup(block, "class=[\"'][^\"']*\\bstars\\b[^\"']*[\"'][^>]*[\\s\\S]*?</svg>\\s*([^<]+)</span>"))));
            items.add(item);
        }
        return dedupeItems(items);
    }

    private String extractGhxiListIcon(String block, String pageUrl)
    {
        String imageBlock = firstNonBlank(
            firstRegexGroup(block, "<a[^>]+class=[\"'][^\"']*\\bitem-img-inner\\b[^\"']*[\"'][^>]*>([\\s\\S]*?)</a>"),
            block);
        List<String> candidates = new ArrayList<String>();
        Matcher matcher = Pattern.compile("(?:data-original|data-src|src)=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE).matcher(imageBlock);
        while (matcher.find())
        {
            addUniqueUrl(candidates, absoluteUrl(pageUrl, matcher.group(1)));
        }
        for (String candidate : candidates)
        {
            String lower = StringUtils.defaultString(candidate).toLowerCase(Locale.ROOT);
            if (isContentImage(candidate) && !lower.contains("/lazy.png") && !lower.contains("/assets/images/lazy"))
            {
                return candidate;
            }
        }
        return "";
    }

    private List<Map<String, Object>> parseGenericMobileList(String html, String pageUrl, String sourceSite)
    {
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
        Matcher imageMatcher = IMAGE_PATTERN.matcher(html);
        List<String[]> images = new ArrayList<String[]>();
        while (imageMatcher.find())
        {
            images.add(new String[] { absoluteUrl(pageUrl, imageMatcher.group(1)), cleanHtml(imageMatcher.group(2)) });
        }
        Matcher matcher = APP_DETAIL_PATTERN.matcher(html);
        int imageIndex = 0;
        while (matcher.find() && items.size() < SCRAPE_LIMIT)
        {
            String href = matcher.group(1);
            if (!looksLikeDetailLink(href))
            {
                continue;
            }
            String detailUrl = absoluteUrl(pageUrl, href);
            String name = cleanHtml(matcher.group(2));
            if (StringUtils.length(name) < 2 || isNoiseName(name))
            {
                continue;
            }
            String icon = imageIndex < images.size() ? images.get(imageIndex)[0] : "";
            imageIndex++;
            items.add(buildScrapeItem(sourceSite, name, "休闲益智", icon, detailUrl, ""));
        }
        return dedupeItems(items);
    }

    private Map<String, Object> buildScrapeItem(String sourceSite, String name, String category, String icon, String detailUrl, String size)
    {
        String normalizedCategory = normalizeCategory(name + " " + category);
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("contentName", name);
        item.put("contentType", "mobile_game");
        item.put("categoryId", resolveCategoryId(normalizedCategory, "mobile_game"));
        item.put("categoryName", normalizedCategory);
        item.put("summary", "");
        item.put("description", "");
        item.put("iconUrl", icon);
        item.put("coverUrl", icon);
        item.put("screenshotUrlsText", "");
        item.put("tagText", normalizedCategory);
        item.put("versionName", "");
        item.put("fileSizeText", size);
        item.put("apkDownloadUrl", "");
        item.put("downloadProvider", sourceSite);
        item.put("sourceSite", sourceSite);
        item.put("sourceUrl", detailUrl);
        item.put("scoreValue", "0");
        return item;
    }

    private Map<String, Object> buildAppScrapeItem(String sourceSite, String name, String category, String icon, String detailUrl, String size)
    {
        String normalizedCategory = normalizeAppCategory(name + " " + category);
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("contentName", name);
        item.put("contentType", "mobile_app");
        item.put("categoryId", resolveCategoryId(normalizedCategory, "mobile_app"));
        item.put("categoryName", normalizedCategory);
        item.put("summary", "");
        item.put("description", "");
        item.put("iconUrl", icon);
        item.put("coverUrl", icon);
        item.put("screenshotUrlsText", "");
        item.put("tagText", normalizedCategory);
        item.put("versionName", "");
        item.put("fileSizeText", size);
        item.put("apkDownloadUrl", "");
        item.put("downloadProvider", sourceSite);
        item.put("sourceSite", sourceSite);
        item.put("sourceUrl", detailUrl);
        item.put("scoreValue", "0");
        item.put("sourceLikeCount", Long.valueOf(0L));
        item.put("sourceHeatCount", Long.valueOf(0L));
        return item;
    }

    private void applyAccurateCategory(Map<String, Object> item)
    {
        String context = string(item.get("contentName")) + " " + string(item.get("categoryName")) + " " + string(item.get("tagText")) + " "
            + string(item.get("summary")) + " " + string(item.get("description"));
        String currentCategory = string(item.get("categoryName"));
        String category;
        String lowerContext = context.toLowerCase(Locale.ROOT);
        if (containsAny(lowerContext, "galgame", " gal ", "slg", "r18", "18禁", "18+", "成人", "适合18岁", "绅士", "黄油", "冷狐", "野球拳", "触摸", "催眠", "女角色", "女主互动", "电车", "后辈", "视觉小说", "恋爱模拟", "拔作"))
        {
            category = "成人游戏";
        }
        else if (containsAny(lowerContext, "steam移植", "steam 移植", "steam"))
        {
            category = "steam移植";
        }
        else if (isAllowedGameCategory(currentCategory))
        {
            category = currentCategory;
        }
        else
        {
            category = normalizeCategory(context);
        }
        item.put("contentType", "mobile_game");
        item.put("categoryId", resolveCategoryId(category, "mobile_game"));
        item.put("categoryName", category);
        String tags = normalizeTags(string(item.get("tagText")) + " " + category, category);
        item.put("tagText", tags);
    }

    private void applyAccurateAppCategory(Map<String, Object> item)
    {
        String context = string(item.get("contentName")) + " " + string(item.get("categoryName")) + " " + string(item.get("tagText")) + " "
            + string(item.get("summary")) + " " + string(item.get("description"));
        String category = normalizeAppCategory(context);
        item.put("contentType", "mobile_app");
        item.put("categoryId", resolveCategoryId(category, "mobile_app"));
        item.put("categoryName", category);
        item.put("tagText", normalizeTags(string(item.get("tagText")) + " " + category, category));
    }

    private void enrichFromDetail(Map<String, Object> item)
    {
        String sourceUrl = string(item.get("sourceUrl"));
        if (StringUtils.isBlank(sourceUrl))
        {
            return;
        }
        try
        {
            String sourceSite = string(item.get("sourceSite"));
            String detailHtml = fetchText(sourceUrl, sourceUrl, false);
            enrichBySourceDownloadApi(sourceSite, sourceUrl, detailHtml, item);
            String apk = firstNonBlank(string(item.get("apkDownloadUrl")),
                firstNonBlank("87g".equals(sourceSite) ? extract87gApkDownloadUrl(detailHtml) : "",
                    firstMatch(detailHtml, APK_PATTERN)));
            if (StringUtils.isNotBlank(apk))
            {
                item.put("apkDownloadUrl", apk);
            }
            enrichCommonFields(detailHtml, sourceUrl, item);
            String size = string(item.get("fileSizeText"));
            if (StringUtils.isBlank(size))
            {
                item.put("fileSizeText", "ghxi".equals(sourceSite) ? extractGhxiFileSizeText(detailHtml) : firstMatch(cleanHtml(detailHtml), SIZE_PATTERN));
            }
            if (!"ghxi".equals(sourceSite))
            {
                List<String> shots = filterScreenshotImages(extractPreferredImages(detailHtml, sourceUrl, 16), string(item.get("iconUrl")));
                if (!shots.isEmpty())
                {
                    item.put("screenshotUrlsText", StringUtils.join(shots, "\n"));
                    if (StringUtils.isBlank(string(item.get("coverUrl"))))
                    {
                        item.put("coverUrl", shots.get(0));
                    }
                }
            }
        }
        catch (Exception ignored)
        {
            item.put("remark", "详情页抓取失败，请检查链接是否可访问。");
        }
    }

    public int validateExistingDownloadUrls(String sourceSite)
    {
        ensureSchema();
        List<Object> args = new ArrayList<Object>();
        StringBuilder sql = new StringBuilder("select content_id, content_name, source_site, apk_download_url from gk_app_content where 1 = 1");
        if (StringUtils.isNotBlank(sourceSite))
        {
            sql.append(" and source_site = ?");
            args.add(sourceSite);
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), args.toArray());
        int invalid = 0;
        for (Map<String, Object> row : rows)
        {
            String url = string(row.get("apk_download_url"));
            if (StringUtils.isNotBlank(url) && isValidPackageUrl(url))
            {
                continue;
            }
            Long contentId = longValue(row.get("content_id"));
            String refreshedUrl = refreshDownloadUrl(contentId);
            if (StringUtils.isNotBlank(refreshedUrl) && isValidPackageUrl(refreshedUrl))
            {
                jdbcTemplate.update("update gk_app_content set publish_status = 'published', apk_download_url = ?, remark = ?, update_by = 'download-validator', update_time = now() where content_id = ?",
                    refreshedUrl, "Download URL auto repaired and republished.", contentId);
                continue;
            }
            jdbcTemplate.update("update gk_app_content set publish_status = 'draft', apk_download_url = '', remark = ?, update_by = 'download-validator', update_time = now() where content_id = ?",
                "下载链返回 HTML/防盗链页面，未获取到真实 APK，已转入草稿等待补链。", contentId);
            invalid++;
        }
        return invalid;
    }

    private void validateApkDownloadUrl(Map<String, Object> item)
    {
        String apkUrl = string(item.get("apkDownloadUrl"));
        item.put("directDownloadReady", "0");
        if (StringUtils.isBlank(apkUrl))
        {
            return;
        }
        String absoluteUrl = absoluteUrl(string(item.get("sourceUrl")), apkUrl);
        if (isValidPackageUrl(absoluteUrl))
        {
            item.put("apkDownloadUrl", absoluteUrl);
            item.put("directDownloadReady", "1");
            return;
        }
        if ("ghxi".equals(string(item.get("sourceSite"))) && isGhxiAuthorizedJumpUrl(absoluteUrl))
        {
            String packageUrl = resolveGhxiJumpPackageUrl(absoluteUrl, string(item.get("sourceUrl")));
            if (StringUtils.isNotBlank(packageUrl) && isValidPackageUrl(packageUrl))
            {
                item.put("apkDownloadUrl", packageUrl);
                item.put("downloadProvider", "ghxi-direct");
                item.put("directDownloadReady", "1");
                return;
            }
            item.put("apkDownloadUrl", "");
            item.put("remark", "GHXi返回的是直链中转页，不是真实APK文件；已留草稿等待源站授权接口返回真实安装包。");
            return;
        }
        if ("ghxi".equals(string(item.get("sourceSite"))) && isGhxiPublicDownloadUrl(absoluteUrl))
        {
            item.put("apkDownloadUrl", absoluteUrl);
            item.put("remark", "公开页提供的是网盘/项目页链接，不是可直接下载的APK直链，已留草稿待补直链。");
            return;
        }
        item.put("apkDownloadUrl", "");
        item.put("remark", "下载链返回 HTML/防盗链页面，未获取到真实 APK，已留草稿待补链。");
    }

    private boolean isValidPackageUrl(String targetUrl)
    {
        if (StringUtils.isBlank(targetUrl))
        {
            return false;
        }
        HttpURLConnection connection = null;
        try
        {
            connection = (HttpURLConnection) new URL(targetUrl).openConnection();
            connection.setInstanceFollowRedirects(true);
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(12000);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 GuoKeGAME App");
            connection.setRequestProperty("Accept", "application/vnd.android.package-archive,application/octet-stream,*/*");
            connection.setRequestProperty("Referer", downloadReferer(targetUrl));
            connection.setRequestProperty("Connection", "close");
            connection.setRequestProperty("Range", "bytes=0-15");
            int status = connection.getResponseCode();
            if (status >= 400)
            {
                return false;
            }
            String contentType = StringUtils.defaultString(connection.getContentType()).toLowerCase(Locale.ROOT);
            if (contentType.contains("text/html") || contentType.contains("json") || contentType.contains("xml"))
            {
                return false;
            }
            byte[] buffer = new byte[16];
            int read;
            try (InputStream input = connection.getInputStream())
            {
                read = input.read(buffer);
            }
            if (read >= 2)
            {
                String prefix = new String(buffer, 0, Math.min(read, 8), StandardCharsets.ISO_8859_1).toLowerCase(Locale.ROOT);
                if (prefix.startsWith("<!doctyp") || prefix.startsWith("<html") || prefix.startsWith("{"))
                {
                    return false;
                }
                return true;
            }
            return StringUtils.defaultString(targetUrl).toLowerCase(Locale.ROOT).contains(".apk");
        }
        catch (Exception ex)
        {
            return false;
        }
        finally
        {
            if (connection != null)
            {
                connection.disconnect();
            }
        }
    }

    private boolean isGhxiAuthorizedJumpUrl(String targetUrl)
    {
        try
        {
            String lower = StringUtils.defaultString(targetUrl).toLowerCase(Locale.ROOT);
            String host = StringUtils.defaultString(new URL(targetUrl).getHost()).toLowerCase(Locale.ROOT);
            return (host.endsWith("mycsdn.cn") || host.endsWith("ghpym.com"))
                && (lower.contains("/jmp.php?") || lower.contains("/d/") || lower.contains("p="));
        }
        catch (Exception ignored)
        {
            return false;
        }
    }

    private String downloadReferer(String targetUrl)
    {
        try
        {
            String host = StringUtils.defaultString(new URL(targetUrl).getHost()).toLowerCase(Locale.ROOT);
            if (host.endsWith("87g.com") || host.endsWith("gbcass.com"))
            {
                return "https://m.87g.com/";
            }
            if (host.endsWith("doyo.cn") || host.endsWith("elionhu.com"))
            {
                return "https://www.doyo.cn/";
            }
            if (host.endsWith("wankr.com.cn") || host.endsWith("wankr.com"))
            {
                return "https://www.wankr.com.cn/";
            }
            if (host.endsWith("ghxi.com") || host.endsWith("lovestu.com") || host.endsWith("ghpym.com") || host.endsWith("mycsdn.cn"))
            {
                return "https://www.ghxi.com/";
            }
        }
        catch (Exception ignored)
        {
        }
        return "https://guokeyx.com/";
    }

    private void enrichBySourceDownloadApi(String sourceSite, String sourceUrl, String detailHtml, Map<String, Object> item)
    {
        if ("ghxi".equals(sourceSite))
        {
            enrichGhxiDownload(sourceUrl, detailHtml, item);
            return;
        }
        if ("87g".equals(sourceSite))
        {
            enrich87gDownload(sourceUrl, detailHtml, item);
            return;
        }
        if (!"wankr".equals(sourceSite) && !"doyo".equals(sourceSite))
        {
            return;
        }
        Matcher down = DOWNBTN_PATTERN.matcher(detailHtml);
        if (!down.find())
        {
            item.put("remark", "详情页未发现安卓下载按钮标识，已留草稿待补链。");
            return;
        }
        String apiUrl = absoluteUrl(sourceUrl, "/downs/detail/" + down.group(1) + "/" + down.group(2) + "?_=" + System.currentTimeMillis());
        try
        {
            String json = fetchText(apiUrl, sourceUrl, true);
            String andUrl = jsonString(json, JSON_AND_URL_PATTERN);
            if (StringUtils.isNotBlank(andUrl))
            {
                item.put("apkDownloadUrl", absoluteUrl(sourceUrl, andUrl));
            }
            String name = jsonString(json, JSON_NAME_PATTERN);
            if (StringUtils.isNotBlank(name))
            {
                item.put("contentName", name);
            }
            String type = jsonString(json, JSON_TYPE_PATTERN);
            if (StringUtils.isNotBlank(type))
            {
                String category = normalizeCategory(type);
                item.put("categoryId", resolveCategoryId(category, "mobile_game"));
                item.put("categoryName", category);
                item.put("tagText", category);
            }
            String size = jsonString(json, JSON_SIZE_PATTERN);
            if (StringUtils.isNotBlank(size) && StringUtils.isBlank(string(item.get("fileSizeText"))))
            {
                item.put("fileSizeText", normalizeDownloadSize(size));
            }
            String packageName = jsonString(json, JSON_PKG_PATTERN);
            if (StringUtils.isNotBlank(packageName))
            {
                item.put("packageName", packageName);
            }
            if (StringUtils.isBlank(andUrl))
            {
                item.put("remark", "下载接口无安卓地址，已留草稿待补链。");
            }
        }
        catch (Exception ex)
        {
            item.put("remark", "下载接口解析失败：" + StringUtils.abbreviate(ex.getMessage(), 160));
        }
    }

    private void enrich87gDownload(String sourceUrl, String detailHtml, Map<String, Object> item)
    {
        String detailId = extract87gDetailId(sourceUrl);
        if (StringUtils.isNotBlank(detailId))
        {
            String mobileDownUrl = "https://m.87g.com/down/" + detailId + "/";
            String redirected = resolveRedirectLocation(mobileDownUrl, "https://m.87g.com/");
            if (StringUtils.isNotBlank(redirected))
            {
                item.put("apkDownloadUrl", redirected);
                item.put("downloadProvider", "87g-mobile-down");
                return;
            }
        }
        String pageUrl = extract87gApkDownloadUrl(detailHtml);
        if (StringUtils.isNotBlank(pageUrl))
        {
            item.put("apkDownloadUrl", absoluteUrl(sourceUrl, pageUrl));
        }
    }

    private String extract87gDetailId(String url)
    {
        Matcher matcher = G87_DETAIL_ID_PATTERN.matcher(StringUtils.defaultString(url));
        return matcher.find() ? matcher.group(1) : "";
    }

    private String resolveRedirectLocation(String url, String referer)
    {
        HttpURLConnection connection = null;
        try
        {
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(12000);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Mobile Safari/537.36 GuoKeGAME");
            connection.setRequestProperty("Referer", referer);
            connection.setRequestProperty("Accept", "*/*");
            int status = connection.getResponseCode();
            if (status >= 300 && status < 400)
            {
                return absoluteUrl(url, connection.getHeaderField("Location"));
            }
        }
        catch (Exception ignored)
        {
        }
        finally
        {
            if (connection != null)
            {
                connection.disconnect();
            }
        }
        return "";
    }

    private void enrichGhxiDownload(String sourceUrl, String detailHtml, Map<String, Object> item)
    {
        List<String> candidates = new ArrayList<String>();
        List<String> publicUrls = extractGhxiPublicDownloadUrls(detailHtml);
        if (!publicUrls.isEmpty())
        {
            item.put("publicDownloadUrlsText", StringUtils.join(publicUrls, "\n"));
        }
        addUniqueUrls(candidates, extractGhxiDirectCandidates(detailHtml));
        addUniqueUrls(candidates, requestGhxiLegacyVipdownUrls(sourceUrl, detailHtml, item));
        addUniqueUrls(candidates, requestGhxiVipDirectUrls(sourceUrl, detailHtml, item));
        for (String candidate : candidates)
        {
            String url = absoluteUrl(sourceUrl, candidate);
            String packageUrl = normalizeGhxiDirectPackageUrl(url, sourceUrl);
            if (StringUtils.isNotBlank(packageUrl))
            {
                item.put("apkDownloadUrl", packageUrl);
                item.put("downloadProvider", "ghxi-direct");
                item.put("directDownloadReady", "1");
                if (StringUtils.isBlank(string(item.get("fileSizeText"))))
                {
                    item.put("fileSizeText", remotePackageSizeText(packageUrl));
                }
                item.put("remark", "GHXi direct APK link resolved with configured login state.");
                return;
            }
        }
        if (StringUtils.isBlank(string(item.get("remark"))) && detailHtml.contains("vipdown-form"))
        {
            if (StringUtils.isBlank(configuredCookieForUrl(sourceUrl)))
            {
                item.put("remark", "GHXi直链需要后台配置有效登录Cookie或账号；公开网盘链接：" + StringUtils.abbreviate(StringUtils.join(publicUrls, " "), 260));
            }
            else
            {
                item.put("remark", "GHXi登录态未返回可用APK直链，可能是当日直链次数已用完、资源仅VIP可取或详情页未渲染直链按钮。公开网盘链接：" + StringUtils.abbreviate(StringUtils.join(publicUrls, " "), 220));
            }
        }
    }

    private String normalizeGhxiDirectPackageUrl(String candidateUrl, String referer)
    {
        String url = absoluteUrl(referer, candidateUrl);
        if (StringUtils.isBlank(url))
        {
            return "";
        }
        if (isValidPackageUrl(url))
        {
            return url;
        }
        if (isGhxiAuthorizedJumpUrl(url))
        {
            String resolved = resolveGhxiJumpPackageUrl(url, referer);
            if (StringUtils.isNotBlank(resolved) && isValidPackageUrl(resolved))
            {
                return resolved;
            }
        }
        return "";
    }

    private String resolveGhxiJumpPackageUrl(String jumpUrl, String referer)
    {
        try
        {
            String html = fetchText(jumpUrl, StringUtils.defaultIfBlank(referer, "https://www.ghxi.com/"), false);
            String direct = firstNonBlank(
                firstMatch(html, APK_PATTERN),
                firstRegexGroup(html, "<a[^>]+href=[\"']([^\"']+\\.(?:apk|xapk|apks|apkm)(?:\\?[^\"']*)?)[\"'][^>]*>"),
                extractGhxiDownloadButtonUrl(html, jumpUrl));
            if (StringUtils.isBlank(direct))
            {
                return "";
            }
            String absolute = absoluteUrl(jumpUrl, direct);
            return isValidPackageUrl(absolute) ? absolute : "";
        }
        catch (Exception ignored)
        {
            return "";
        }
    }

    private List<String> requestGhxiLegacyVipdownUrls(String sourceUrl, String detailHtml, Map<String, Object> item)
    {
        List<String> urls = new ArrayList<String>();
        if (StringUtils.isBlank(configuredCookieForUrl(sourceUrl)))
        {
            return urls;
        }
        String c = cleanHtml(firstRegexGroup(detailHtml, GHXI_VIPDOWN_C_PATTERN.pattern())).replace("&amp;", "&");
        if (StringUtils.isBlank(c))
        {
            return urls;
        }
        try
        {
            Map<String, String> form = new LinkedHashMap<String, String>();
            form.put("action", "vipdown_getvipdown");
            form.put("c", c);
            String html = postForm("https://www.ghxi.com/wp-admin/admin-ajax.php", sourceUrl, form);
            Matcher matcher = Pattern.compile("href=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE).matcher(StringUtils.defaultString(html));
            while (matcher.find())
            {
                addUniqueUrl(urls, unescapeHtml(matcher.group(1)));
            }
            addUniqueUrls(urls, extractGhxiDirectCandidates(html));
            if (urls.isEmpty())
            {
                String text = cleanHtml(html);
                if (StringUtils.isNotBlank(text))
                {
                    item.put("remark", "GHXi vipdown direct link unavailable: " + StringUtils.abbreviate(text, 180));
                }
            }
        }
        catch (Exception ex)
        {
            item.put("remark", "GHXi vipdown request failed: " + StringUtils.abbreviate(ex.getMessage(), 180));
        }
        return urls;
    }

    private List<String> requestGhxiVipDirectUrls(String sourceUrl, String detailHtml, Map<String, Object> item)
    {
        List<String> urls = new ArrayList<String>();
        if (StringUtils.isBlank(configuredCookieForUrl(sourceUrl)))
        {
            return urls;
        }
        String postId = firstNonBlank(firstGhxiOdPostId(detailHtml), firstRegexGroup(detailHtml, GHXI_POST_ID_PATTERN.pattern()));
        List<String> srcList = extractGhxiOdSources(detailHtml);
        if (StringUtils.isBlank(postId) || srcList.isEmpty())
        {
            return urls;
        }
        String ajaxUrl = firstNonBlank(
            unescapeJson(firstRegexGroup(detailHtml, "\"ajax_url\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"")),
            "https://www.ghxi.com/wp-admin/admin-ajax.php");
        for (String src : srcList)
        {
            try
            {
                Map<String, String> form = new LinkedHashMap<String, String>();
                form.put("action", "gh_vip_down");
                form.put("fun", "getOdRUrl");
                form.put("src", src);
                form.put("post_id", postId);
                String json = postForm(ajaxUrl, sourceUrl, form);
                addUniqueUrls(urls, extractUrlsFromGhxiAjaxJson(json));
                if (urls.isEmpty())
                {
                    String message = ghxiAjaxMessage(json);
                    if (StringUtils.isNotBlank(message))
                    {
                        item.put("remark", "GHXi direct link unavailable: " + StringUtils.abbreviate(message, 180));
                    }
                }
            }
            catch (Exception ex)
            {
                item.put("remark", "GHXi direct link request failed: " + StringUtils.abbreviate(ex.getMessage(), 180));
            }
        }
        return urls;
    }

    private List<String> extractGhxiOdSources(String detailHtml)
    {
        List<String> sources = new ArrayList<String>();
        Matcher matcher = GHXI_OD_SRC_PATTERN.matcher(StringUtils.defaultString(detailHtml));
        while (matcher.find())
        {
            addUniqueUrl(sources, cleanHtml(matcher.group(1)));
        }
        matcher = GHXI_OD_SRC_REVERSED_PATTERN.matcher(StringUtils.defaultString(detailHtml));
        while (matcher.find())
        {
            addUniqueUrl(sources, cleanHtml(matcher.group(1)));
        }
        return sources;
    }

    private String firstGhxiOdPostId(String detailHtml)
    {
        Matcher matcher = GHXI_OD_POST_ID_PATTERN.matcher(StringUtils.defaultString(detailHtml));
        if (!matcher.find())
        {
            return "";
        }
        return firstNonBlank(matcher.group(1), matcher.group(2));
    }

    private List<String> extractGhxiDirectCandidates(String html)
    {
        List<String> urls = new ArrayList<String>();
        Matcher matcher = GHXI_DIRECT_CANDIDATE_PATTERN.matcher(StringUtils.defaultString(html).replace("&amp;", "&"));
        while (matcher.find() && urls.size() < 12)
        {
            addUniqueUrl(urls, cleanHtml(matcher.group(0)));
        }
        return urls;
    }

    private List<String> extractUrlsFromGhxiAjaxJson(String json)
    {
        List<String> urls = new ArrayList<String>();
        if (StringUtils.isBlank(json))
        {
            return urls;
        }
        try
        {
            JSONObject root = JSON.parseObject(json);
            collectGhxiJsonUrls(root, urls);
        }
        catch (Exception ignored)
        {
            Matcher matcher = Pattern.compile("\"url\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"", Pattern.CASE_INSENSITIVE).matcher(json);
            while (matcher.find())
            {
                addUniqueUrl(urls, unescapeJson(matcher.group(1)));
            }
            addUniqueUrls(urls, extractGhxiLinksFromHtml(json));
        }
        return urls;
    }

    private void collectGhxiJsonUrls(Object node, List<String> urls)
    {
        if (node == null || urls.size() >= 12)
        {
            return;
        }
        if (node instanceof JSONObject)
        {
            JSONObject object = (JSONObject) node;
            for (String key : object.keySet())
            {
                Object value = object.get(key);
                if ("url".equalsIgnoreCase(key) || "download_url".equalsIgnoreCase(key) || "link".equalsIgnoreCase(key))
                {
                    addUniqueUrl(urls, string(value));
                }
                collectGhxiJsonUrls(value, urls);
            }
            return;
        }
        if (node instanceof JSONArray)
        {
            JSONArray array = (JSONArray) node;
            for (int i = 0; i < array.size(); i++)
            {
                collectGhxiJsonUrls(array.get(i), urls);
            }
            return;
        }
        if (node instanceof String)
        {
            String value = (String) node;
            if (value.startsWith("http://") || value.startsWith("https://"))
            {
                addUniqueUrl(urls, value);
            }
            addUniqueUrls(urls, extractGhxiLinksFromHtml(value));
        }
    }

    private String ghxiAjaxMessage(String json)
    {
        if (StringUtils.isBlank(json))
        {
            return "";
        }
        try
        {
            JSONObject root = JSON.parseObject(json);
            return firstNonBlank(root.getString("msg"), root.getString("message"));
        }
        catch (Exception ignored)
        {
            return cleanHtml(firstNonBlank(
                firstRegexGroup(json, "\"msg\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\""),
                firstRegexGroup(json, "\"message\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"")));
        }
    }

    private void addUniqueUrls(List<String> target, List<String> urls)
    {
        for (String url : urls)
        {
            addUniqueUrl(target, url);
        }
    }

    private void addUniqueUrl(List<String> target, String url)
    {
        String normalized = StringUtils.trimToEmpty(url).replace("&amp;", "&");
        if (StringUtils.isNotBlank(normalized) && !target.contains(normalized))
        {
            target.add(normalized);
        }
    }

    private void enrichCommonFields(String detailHtml, String sourceUrl, Map<String, Object> item)
    {
        String sourceSite = string(item.get("sourceSite"));
        if ("87g".equals(sourceSite))
        {
            String category = cleanHtml(firstRegexGroup(detailHtml, "类别：\\s*<a[^>]*>(.*?)</a>"));
            if (StringUtils.isNotBlank(category))
            {
                category = normalizeCategory(category);
                item.put("categoryId", resolveCategoryId(category, "mobile_game"));
                item.put("categoryName", category);
                item.put("tagText", category);
            }
            String version = cleanHtml(firstRegexGroup(detailHtml, "版本：\\s*([^<\\r\\n]+)"));
            if (StringUtils.isNotBlank(version))
            {
                item.put("versionName", version);
            }
            String size = cleanHtml(firstRegexGroup(detailHtml, "大小：\\s*([^<\\r\\n]+)"));
            if (StringUtils.isNotBlank(size))
            {
                item.put("fileSizeText", size);
            }
            String pkg = cleanHtml(firstRegexGroup(detailHtml, "包名：</span>\\s*<span[^>]*title=[\"']([^\"']+)"));
            if (StringUtils.isNotBlank(pkg))
            {
                item.put("packageName", pkg);
            }
            String android = jsonLikeVar(detailHtml, "androidurl");
            if (StringUtils.isNotBlank(android))
            {
                item.put("apkDownloadUrl", absoluteUrl(sourceUrl, android));
            }
            String score = cleanHtml(firstRegexGroup(detailHtml, "id=[\"']gm_score[\"'][^>]*>([0-9.]+)"));
            if (StringUtils.isBlank(score))
            {
                score = cleanHtml(firstRegexGroup(detailHtml, "var\\s+score\\s*=\\s*[\"']?([0-9.]+)"));
            }
            if (StringUtils.isNotBlank(score))
            {
                item.put("scoreValue", score);
            }
            Long zan = longValue(cleanHtml(firstRegexGroup(detailHtml, "id=[\"']zan[\"'][^>]*>(\\d+)")));
            Long ruo = longValue(cleanHtml(firstRegexGroup(detailHtml, "id=[\"']ruo[\"'][^>]*>(\\d+)")));
            if (zan != null)
            {
                item.put("sourceLikeCount", zan);
                item.put("sourceHeatCount", Long.valueOf(zan.longValue() + (ruo == null ? 0L : ruo.longValue())));
            }
        }
        if ("doyo".equals(sourceSite))
        {
            String score = cleanHtml(firstRegexGroup(detailHtml, "<div\\s+class=[\"']grade[\"'][\\s\\S]*?<strong>([0-9.]+)</strong>"));
            if (StringUtils.isNotBlank(score))
            {
                item.put("scoreValue", score);
            }
            String category = cleanHtml(firstRegexGroup(detailHtml, "游戏类别：\\s*<em>\\s*(.*?)\\s*</em>"));
            if (StringUtils.isNotBlank(category))
            {
                category = normalizeCategory(category);
                item.put("categoryId", resolveCategoryId(category, "mobile_game"));
                item.put("categoryName", category);
            }
            String version = cleanHtml(firstRegexGroup(detailHtml, "游戏版本：\\s*&nbsp;\\s*<em>\\s*(.*?)\\s*</em>"));
            if (StringUtils.isNotBlank(version))
            {
                item.put("versionName", version);
            }
            String size = cleanHtml(firstRegexGroup(detailHtml, "游戏大小：\\s*&nbsp;\\s*<em>\\s*(.*?)\\s*</em>"));
            if (StringUtils.isNotBlank(size))
            {
                item.put("fileSizeText", size);
            }
            String pkg = cleanHtml(firstRegexGroup(detailHtml, "包名：\\s*&nbsp;\\s*<em>\\s*(.*?)\\s*</em>"));
            if (StringUtils.isNotBlank(pkg))
            {
                item.put("packageName", pkg);
            }
            Long heat = longValue(cleanHtml(firstRegexGroup(detailHtml, "下载次数[:：]\\s*</?[^>]*>?(\\d+)")));
            if (heat != null)
            {
                item.put("sourceHeatCount", heat);
            }
        }
        if ("wankr".equals(sourceSite))
        {
            String category = cleanHtml(firstRegexGroup(detailHtml, "类型：\\s*([^<\\s]+)"));
            if (StringUtils.isNotBlank(category))
            {
                category = normalizeCategory(category);
                item.put("categoryId", resolveCategoryId(category, "mobile_game"));
                item.put("categoryName", category);
            }
            String version = cleanHtml(firstRegexGroup(detailHtml, "当前版本\\s*:\\s*<span>\\s*(.*?)\\s*</span>"));
            if (StringUtils.isNotBlank(version))
            {
                item.put("versionName", version);
            }
            String size = cleanHtml(firstRegexGroup(detailHtml, "大小：\\s*([^<\\s]+)"));
            if (StringUtils.isNotBlank(size))
            {
                item.put("fileSizeText", size);
            }
            String pkg = cleanHtml(firstRegexGroup(detailHtml, "包名\\s*:\\s*<span>\\s*(.*?)\\s*</span>"));
            if (StringUtils.isNotBlank(pkg))
            {
                item.put("packageName", pkg);
            }
            if (StringUtils.isBlank(string(item.get("scoreValue"))) || "0".equals(string(item.get("scoreValue"))))
            {
                item.put("scoreValue", "0");
            }
        }
        if ("ghxi".equals(sourceSite))
        {
            String category = normalizeAppCategory(cleanHtml(firstRegexGroup(detailHtml, "<a[^>]+rel=[\"']category tag[\"'][^>]*>(.*?)</a>")));
            item.put("contentType", "mobile_app");
            item.put("categoryId", resolveCategoryId(category, "mobile_app"));
            item.put("categoryName", category);
            item.put("tagText", category);
            String version = extractVersionName(firstNonBlank(string(item.get("contentName")), cleanHtml(firstRegexGroup(detailHtml, "<h1[^>]*>(.*?)</h1>"))));
            if (StringUtils.isNotBlank(version))
            {
                item.put("versionName", version);
            }
            String detailIcon = extractGhxiDetailIcon(detailHtml, sourceUrl);
            if (StringUtils.isNotBlank(detailIcon))
            {
                item.put("iconUrl", detailIcon);
            }
            String fileSize = extractGhxiFileSizeText(detailHtml);
            if (StringUtils.isNotBlank(fileSize))
            {
                item.put("fileSizeText", fileSize);
            }
            Long likeCount = parseCountText(cleanHtml(firstRegexGroup(detailHtml, "entry-action-num[\"'][^>]*>\\s*\\(?\\s*([0-9.Kk万]+)\\s*\\)?")));
            if (likeCount.longValue() > 0L)
            {
                item.put("sourceLikeCount", likeCount);
            }
            List<String> publicUrls = extractGhxiPublicDownloadUrls(detailHtml);
            if (!publicUrls.isEmpty())
            {
                item.put("publicDownloadUrlsText", StringUtils.join(publicUrls, "\n"));
            }
            String directApk = firstMatch(detailHtml, APK_PATTERN);
            if (StringUtils.isNotBlank(directApk))
            {
                item.put("apkDownloadUrl", absoluteUrl(sourceUrl, directApk));
                item.put("downloadProvider", "ghxi-direct");
            }
            List<String> ghxiImages = filterScreenshotImages(extractGhxiImages(detailHtml, sourceUrl, 1), string(item.get("iconUrl")));
            if (!ghxiImages.isEmpty())
            {
                item.put("screenshotUrlsText", ghxiImages.get(0));
                item.put("coverUrl", ghxiImages.get(0));
            }
        }
        String title = cleanHtml(firstRegexGroup(detailHtml, "<h1[^>]*>(.*?)</h1>"));
        if (StringUtils.isNotBlank(title))
        {
            item.put("contentName", "ghxi".equals(sourceSite) ? cleanGhxiTitle(title) : title);
        }
        String description = extractSourceDescription(sourceSite, detailHtml);
        if (StringUtils.isNotBlank(description))
        {
            item.put("description", StringUtils.abbreviate(description, 1800));
            if (StringUtils.isBlank(string(item.get("summary"))))
            {
                item.put("summary", StringUtils.abbreviate(description, 220));
            }
        }
    }

    private String firstRegexGroup(String source, String regex)
    {
        Matcher matcher = Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(StringUtils.defaultString(source));
        return matcher.find() ? matcher.group(1) : "";
    }

    private String sliceHtmlFromMarker(String html, String startMarker, String endMarker)
    {
        String source = StringUtils.defaultString(html);
        int start = source.indexOf(startMarker);
        if (start < 0)
        {
            return "";
        }
        int end = StringUtils.isBlank(endMarker) ? -1 : source.indexOf(endMarker, start + startMarker.length());
        if (end < 0)
        {
            end = source.length();
        }
        return source.substring(start, end);
    }

    private String extractDivByClass(String html, String className)
    {
        return firstRegexGroup(html, "<div[^>]+class=[\"'][^\"']*\\b" + Pattern.quote(className) + "\\b[^\"']*[\"'][^>]*>([\\s\\S]{40,3000}?)</div>");
    }

    private String extractDivById(String html, String id)
    {
        return firstRegexGroup(html, "<div[^>]+id=[\"']" + Pattern.quote(id) + "[\"'][^>]*>([\\s\\S]{40,3000}?)</div>");
    }

    private String jsonLikeVar(String source, String varName)
    {
        return unescapeJson(firstRegexGroup(source, "var\\s+" + Pattern.quote(varName) + "\\s*=\\s*[\"']([^\"']*)[\"']"));
    }

    private String extract87gApkDownloadUrl(String detailHtml)
    {
        String androidUrl = jsonLikeVar(detailHtml, "androidurl");
        if (StringUtils.isNotBlank(androidUrl))
        {
            return androidUrl;
        }
        String buttonUrl = firstRegexGroup(detailHtml, "<a[^>]+href=[\"']([^\"']+\\.apk(?:\\?[^\"']*)?)[\"'][^>]*>\\s*[^<]*(?:安卓|Android|下载)");
        if (StringUtils.isNotBlank(buttonUrl))
        {
            return buttonUrl;
        }
        return firstMatch(detailHtml, APK_PATTERN);
    }

    private String metaDescription(String html)
    {
        String meta = firstRegexGroup(html, "<meta[^>]+name=[\"']description[\"'][^>]+content=[\"']([^\"']+)[\"']");
        if (StringUtils.isBlank(meta))
        {
            meta = firstRegexGroup(html, "<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+name=[\"']description[\"']");
        }
        return cleanHtml(meta);
    }

    private String jsonLdDescription(String html)
    {
        return cleanHtml(unescapeJson(firstRegexGroup(html, "\"description\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"")));
    }

    private String extractSourceDescription(String sourceSite, String detailHtml)
    {
        String description = "";
        if ("87g".equals(sourceSite))
        {
            description = firstNonBlank(jsonLdDescription(detailHtml), metaDescription(detailHtml));
        }
        else if ("doyo".equals(sourceSite))
        {
            description = cleanHtml(firstNonBlank(
                firstNonBlank(extractDivById(detailHtml, "hiddenDetail"), extractDivByClass(detailHtml, "game_intro")),
                firstNonBlank(jsonLdDescription(detailHtml), metaDescription(detailHtml))));
        }
        else if ("wankr".equals(sourceSite))
        {
            description = cleanHtml(firstNonBlank(
                firstNonBlank(extractDivByClass(detailHtml, "cont"), extractDivByClass(detailHtml, "detailCont_left2")),
                firstNonBlank(jsonLdDescription(detailHtml), metaDescription(detailHtml))));
        }
        else if ("ghxi".equals(sourceSite))
        {
            description = cleanHtml(firstNonBlank(
                firstRegexGroup(detailHtml, "<div[^>]+class=[\"'][^\"']*\\bentry-content\\b[^\"']*[\"'][^>]*>[\\s\\S]*?<p>([\\s\\S]*?)</p>"),
                firstNonBlank(jsonLdDescription(detailHtml), metaDescription(detailHtml))));
        }
        if (StringUtils.isBlank(description) || isBadDescription(description))
        {
            description = firstNonBlank(jsonLdDescription(detailHtml), metaDescription(detailHtml));
        }
        if (StringUtils.isBlank(description) || isBadDescription(description))
        {
            description = cleanHtml(firstNonBlank(
                firstNonBlank(extractDivByClass(detailHtml, "jieshao"), extractDivByClass(detailHtml, "cont")),
                firstNonBlank(extractDivByClass(detailHtml, "game_intro"), extractDivById(detailHtml, "hiddenDetail"))));
        }
        return isBadDescription(description) ? "" : description;
    }

    private boolean isBadDescription(String description)
    {
        String text = cleanHtml(description);
        return StringUtils.isBlank(text)
            || text.length() < 18
            || text.contains("游戏下载 手机网游")
            || text.contains("找游戏 找应用")
            || text.contains("游戏资讯 | 游戏评测")
            || text.contains("手游网为您提供");
    }

    private String jsonString(String json, Pattern pattern)
    {
        return unescapeJson(firstMatch(json, pattern));
    }

    private String unescapeJson(String value)
    {
        return StringUtils.defaultString(value)
            .replace("\\/", "/")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
            .trim();
    }

    private String normalizeDownloadSize(String value)
    {
        String text = string(value);
        if (StringUtils.isBlank(text))
        {
            return "";
        }
        text = cleanHtml(text).replaceAll("\\s+", "");
        if (text.matches("\\d+(?:\\.\\d+)?"))
        {
            return text + "MB";
        }
        return text;
    }

    private String extractGhxiDetailIcon(String html, String sourceUrl)
    {
        String icon = firstNonBlank(
            firstRegexGroup(html, "<meta[^>]+property=[\"']og:image[\"'][^>]+content=[\"']([^\"']+)[\"']"),
            firstRegexGroup(html, "<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+property=[\"']og:image[\"']"),
            firstRegexGroup(html, "has-post-thumbnail[\\s\\S]{0,1800}?(?:data-original|data-src|src)=[\"']([^\"']+)"));
        icon = absoluteUrl(sourceUrl, icon);
        return isContentImage(icon) ? icon : "";
    }

    private String extractGhxiFileSizeText(String html)
    {
        String text = cleanHtml(StringUtils.defaultString(html));
        String size = firstNonBlank(
            firstRegexGroup(text, "(?:文件大小|软件大小|安卓大小|APK大小|应用大小|大小)\\s*[:：]\\s*(\\d+(?:\\.\\d+)?\\s*(?:MB|M|GB|G|KB|K))"),
            firstRegexGroup(text, "(\\d+(?:\\.\\d+)?\\s*(?:MB|M|GB|G|KB|K))\\s*(?:\\|\\s*)?(?:Android|安卓|APK|直链|下载)"));
        return normalizeDownloadSize(size);
    }

    private String remotePackageSizeText(String packageUrl)
    {
        HttpURLConnection connection = null;
        try
        {
            connection = (HttpURLConnection) new URL(packageUrl).openConnection();
            connection.setInstanceFollowRedirects(true);
            connection.setRequestMethod("HEAD");
            connection.setConnectTimeout(6000);
            connection.setReadTimeout(8000);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 GuoKeGAME App");
            connection.setRequestProperty("Referer", downloadReferer(packageUrl));
            long length = connection.getContentLengthLong();
            if (length <= 0L)
            {
                return "";
            }
            double mb = length / 1024D / 1024D;
            return mb >= 1024D ? String.format(Locale.ROOT, "%.2fGB", mb / 1024D) : String.format(Locale.ROOT, "%.2fMB", mb);
        }
        catch (Exception ignored)
        {
            return "";
        }
        finally
        {
            if (connection != null)
            {
                connection.disconnect();
            }
        }
    }

    private String fetchText(String targetUrl)
    {
        return fetchText(targetUrl, "", false);
    }

    private String fetchText(String targetUrl, String referer, boolean ajax)
    {
        try
        {
            HttpURLConnection connection = (HttpURLConnection) new URL(targetUrl).openConnection();
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(18000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/126 Safari/537.36");
            connection.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            if (StringUtils.isNotBlank(referer))
            {
                connection.setRequestProperty("Referer", referer);
            }
            String cookie = configuredCookieForUrl(targetUrl);
            if (StringUtils.isNotBlank(cookie))
            {
                connection.setRequestProperty("Cookie", cookie);
            }
            if (ajax)
            {
                connection.setRequestProperty("X-Requested-With", "XMLHttpRequest");
                connection.setRequestProperty("Accept", "application/json,text/javascript,*/*;q=0.8");
            }
            byte[] bytes;
            try (InputStream input = connection.getInputStream(); ByteArrayOutputStream output = new ByteArrayOutputStream())
            {
                byte[] buffer = new byte[8192];
                int length;
                while ((length = input.read(buffer)) != -1)
                {
                    output.write(buffer, 0, length);
                }
                bytes = output.toByteArray();
            }
            String charset = detectCharset(connection.getContentType(), bytes);
            return new String(bytes, Charset.forName(charset));
        }
        catch (Exception ex)
        {
            throw new IllegalArgumentException("Fetch source page failed: " + ex.getMessage());
        }
    }

    private String postForm(String targetUrl, String referer, Map<String, String> form)
    {
        try
        {
            byte[] body = buildFormBody(form).getBytes(StandardCharsets.UTF_8);
            HttpURLConnection connection = (HttpURLConnection) new URL(targetUrl).openConnection();
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(18000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/126 Safari/537.36");
            connection.setRequestProperty("Accept", "application/json,text/javascript,*/*;q=0.8");
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
            connection.setRequestProperty("X-Requested-With", "XMLHttpRequest");
            if (StringUtils.isNotBlank(referer))
            {
                connection.setRequestProperty("Referer", referer);
            }
            String cookie = configuredCookieForUrl(targetUrl);
            if (StringUtils.isBlank(cookie))
            {
                cookie = configuredCookieForUrl(referer);
            }
            if (StringUtils.isNotBlank(cookie))
            {
                connection.setRequestProperty("Cookie", cookie);
            }
            try (java.io.OutputStream output = connection.getOutputStream())
            {
                output.write(body);
            }
            byte[] bytes;
            try (InputStream input = connection.getInputStream(); ByteArrayOutputStream output = new ByteArrayOutputStream())
            {
                byte[] buffer = new byte[4096];
                int length;
                while ((length = input.read(buffer)) != -1)
                {
                    output.write(buffer, 0, length);
                }
                bytes = output.toByteArray();
            }
            String charset = detectCharset(connection.getContentType(), bytes);
            return new String(bytes, Charset.forName(charset));
        }
        catch (Exception ex)
        {
            throw new IllegalArgumentException("Post source API failed: " + ex.getMessage());
        }
    }

    private String buildFormBody(Map<String, String> form)
    {
        List<String> parts = new ArrayList<String>();
        for (Map.Entry<String, String> entry : form.entrySet())
        {
            try
            {
                parts.add(URLEncoder.encode(entry.getKey(), "UTF-8") + "="
                    + URLEncoder.encode(StringUtils.defaultString(entry.getValue()), "UTF-8"));
            }
            catch (Exception ignored)
            {
            }
        }
        return StringUtils.join(parts, "&");
    }

    private SimpleHttpResponse simpleHttp(String method, String targetUrl, String referer, String cookie, String body)
    {
        HttpURLConnection connection = null;
        try
        {
            connection = (HttpURLConnection) new URL(targetUrl).openConnection();
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(18000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestMethod(method);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/126 Safari/537.36");
            connection.setRequestProperty("Accept", "text/html,application/json,text/javascript,*/*;q=0.8");
            if (StringUtils.isNotBlank(referer))
            {
                connection.setRequestProperty("Referer", referer);
            }
            if (StringUtils.isNotBlank(cookie))
            {
                connection.setRequestProperty("Cookie", cookie);
            }
            if ("POST".equalsIgnoreCase(method))
            {
                byte[] bytes = StringUtils.defaultString(body).getBytes(StandardCharsets.UTF_8);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                connection.setRequestProperty("X-Requested-With", "XMLHttpRequest");
                try (java.io.OutputStream output = connection.getOutputStream())
                {
                    output.write(bytes);
                }
            }
            byte[] bytes;
            try (InputStream input = connection.getInputStream(); ByteArrayOutputStream output = new ByteArrayOutputStream())
            {
                byte[] buffer = new byte[4096];
                int length;
                while ((length = input.read(buffer)) != -1)
                {
                    output.write(buffer, 0, length);
                }
                bytes = output.toByteArray();
            }
            return new SimpleHttpResponse(new String(bytes, Charset.forName(detectCharset(connection.getContentType(), bytes))), connection.getHeaderFields());
        }
        catch (Exception ex)
        {
            throw new IllegalArgumentException("GHXi login request failed: " + ex.getMessage());
        }
        finally
        {
            if (connection != null)
            {
                connection.disconnect();
            }
        }
    }

    private String mergeCookieHeaders(String first, String second)
    {
        Map<String, String> cookies = new LinkedHashMap<String, String>();
        collectCookies(cookies, first);
        collectCookies(cookies, second);
        List<String> parts = new ArrayList<String>();
        for (Map.Entry<String, String> entry : cookies.entrySet())
        {
            parts.add(entry.getKey() + "=" + entry.getValue());
        }
        return StringUtils.join(parts, "; ");
    }

    private void collectCookies(Map<String, String> cookies, String header)
    {
        if (StringUtils.isBlank(header))
        {
            return;
        }
        String[] parts = header.split(";\\s*|,\\s*(?=[^;,=]+=[^;,]+)");
        for (String part : parts)
        {
            int idx = part.indexOf('=');
            if (idx <= 0)
            {
                continue;
            }
            String name = part.substring(0, idx).trim();
            String value = part.substring(idx + 1).trim();
            if (StringUtils.isNotBlank(name) && !containsAny(name.toLowerCase(Locale.ROOT), "path", "expires", "max-age", "domain", "samesite", "secure", "httponly"))
            {
                cookies.put(name, value);
            }
        }
    }

    private String configuredCookieForUrl(String targetUrl)
    {
        try
        {
            String host = StringUtils.defaultString(new URL(targetUrl).getHost()).toLowerCase(Locale.ROOT);
            if (!host.endsWith("ghxi.com"))
            {
                return "";
            }
            String configured = readConfigValue("gk.app.scrape.ghxi.cookie");
            if (StringUtils.isNotBlank(configured))
            {
                return configured;
            }
            if (StringUtils.isNotBlank(ghxiCookieCache) && System.currentTimeMillis() - ghxiCookieCacheAt < TimeUnit.HOURS.toMillis(6))
            {
                return ghxiCookieCache;
            }
            return loginGhxiAndStoreCookie();
        }
        catch (Exception ignored)
        {
            return "";
        }
    }

    private String readConfigValue(String key)
    {
        try
        {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList("select config_value from sys_config where config_key = ? limit 1", key);
            return rows.isEmpty() ? "" : string(rows.get(0).get("config_value"));
        }
        catch (Exception ignored)
        {
            return "";
        }
    }

    private int updateConfigValue(String key, String value, String loginName)
    {
        return jdbcTemplate.update("update sys_config set config_value = ?, update_by = ?, update_time = now() where config_key = ?",
            StringUtils.defaultString(value), StringUtils.defaultString(loginName, "codex"), key);
    }

    private String loginGhxiAndStoreCookie()
    {
        String username = readConfigValue("gk.app.scrape.ghxi.username");
        String password = readConfigValue("gk.app.scrape.ghxi.password");
        if (StringUtils.isBlank(username) || StringUtils.isBlank(password))
        {
            return "";
        }
        try
        {
            SimpleHttpResponse loginPage = simpleHttp("GET", "https://www.ghxi.com/login", "", "", "");
            String cookie = loginPage.cookieHeader();
            String nonce = firstRegexGroup(loginPage.body, "name=[\"']member_form_login_nonce[\"'][^>]+value=[\"']([^\"']+)[\"']");
            if (StringUtils.isBlank(nonce))
            {
                return "";
            }
            Map<String, String> form = new LinkedHashMap<String, String>();
            form.put("user_login", username);
            form.put("user_password", password);
            form.put("remember", "true");
            form.put("member_form_login_nonce", nonce);
            form.put("_wp_http_referer", "/login");
            form.put("action", "wpcom_login");
            SimpleHttpResponse response = simpleHttp("POST", "https://www.ghxi.com/wp-admin/admin-ajax.php", "https://www.ghxi.com/login", cookie, buildFormBody(form));
            cookie = mergeCookieHeaders(cookie, response.cookieHeader());
            if (!isGhxiLoginSuccessful(response.body) || StringUtils.isBlank(cookie))
            {
                return "";
            }
            ghxiCookieCache = cookie;
            ghxiCookieCacheAt = System.currentTimeMillis();
            if (cookie.length() <= 3900)
            {
                jdbcTemplate.update("update sys_config set config_value = ?, update_by = 'codex', update_time = now() where config_key = 'gk.app.scrape.ghxi.cookie'", cookie);
            }
            return cookie;
        }
        catch (Exception ignored)
        {
            return "";
        }
    }

    private boolean isGhxiLoginSuccessful(String body)
    {
        if (StringUtils.isBlank(body))
        {
            return false;
        }
        try
        {
            JSONObject root = JSON.parseObject(body);
            String result = firstNonBlank(root.getString("result"), root.getString("code"), root.getString("status"));
            return "1".equals(result) || "200".equals(result) || "success".equalsIgnoreCase(result);
        }
        catch (Exception ignored)
        {
            String normalized = StringUtils.deleteWhitespace(body).toLowerCase(Locale.ROOT);
            return normalized.contains("\"result\":1") || normalized.contains("\"result\":\"1\"")
                || normalized.contains("\"code\":200") || normalized.contains("\"status\":\"success\"");
        }
    }

    private String detectCharset(String contentType, byte[] bytes)
    {
        String source = StringUtils.defaultString(contentType);
        Matcher header = Pattern.compile("charset=([^;]+)", Pattern.CASE_INSENSITIVE).matcher(source);
        if (header.find())
        {
            return header.group(1).replace("\"", "").trim();
        }
        String preview = new String(bytes, 0, Math.min(bytes.length, 4096), StandardCharsets.ISO_8859_1);
        Matcher meta = Pattern.compile("charset=[\"']?([^\"'\\s/>]+)", Pattern.CASE_INSENSITIVE).matcher(preview);
        if (meta.find())
        {
            return meta.group(1).trim();
        }
        return "UTF-8";
    }

    private List<Map<String, Object>> selectPublicCards(String metric, int limit)
    {
        String metricColumn = "download_count".equals(metric) ? "download_count" : ("favorite_count".equals(metric) ? "favorite_count" : "view_count");
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select c.*, coalesce(s.view_count,0) view_count, coalesce(s.download_count,0) download_count, coalesce(s.favorite_count,0) favorite_count from gk_app_content c left join gk_app_content_stat s on s.content_id = c.content_id where c.publish_status = 'published' order by coalesce(s." + metricColumn + ",0) desc, c.sort_order asc, c.content_id desc limit ?", limit);
        List<Map<String, Object>> cards = new ArrayList<Map<String, Object>>();
        int rank = 1;
        for (Map<String, Object> row : rows)
        {
            cards.add(toAppCard(row, rank++));
        }
        return cards;
    }

    private List<Map<String, Object>> selectSearchTrendingCards(int limit)
    {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select c.*, coalesce(s.view_count,0) view_count, coalesce(s.download_count,0) download_count, coalesce(s.favorite_count,0) favorite_count, coalesce(s.search_count,0) search_count from gk_app_content c left join gk_app_content_stat s on s.content_id = c.content_id where c.publish_status = 'published' order by coalesce(s.search_count,0) desc, coalesce(s.last_search_at,c.update_time,c.create_time) desc, c.sort_order asc, c.content_id desc limit ?", limit);
        List<Map<String, Object>> cards = new ArrayList<Map<String, Object>>();
        int rank = 1;
        for (Map<String, Object> row : rows)
        {
            Map<String, Object> card = toAppCard(row, rank);
            long searchCount = longValue(row.get("search_count")) == null ? 0L : longValue(row.get("search_count")).longValue();
            card.put("heat", numberText(Long.valueOf(searchCount), "次搜索"));
            card.put("search_count", Long.valueOf(searchCount));
            card.put("tone", rank == 1 ? "primary" : (rank == 2 ? "gold" : (rank == 3 ? "orange" : "plain")));
            card.put("flag", searchCount > 0 && rank <= 2 ? "up" : "");
            cards.add(card);
            rank++;
        }
        return cards;
    }

    private List<Map<String, Object>> selectPublicCardsByContentType(String contentType, int limit)
    {
        String sql = "select c.*, coalesce(s.view_count,0) view_count, coalesce(s.download_count,0) download_count, coalesce(s.favorite_count,0) favorite_count from gk_app_content c left join gk_app_content_stat s on s.content_id = c.content_id where c.publish_status = 'published' and c.content_type = ? order by c.sort_order asc, coalesce(c.update_time,c.create_time) desc, c.content_id desc";
        List<Map<String, Object>> rows = limit > 0
            ? jdbcTemplate.queryForList(sql + " limit ?", contentType, limit)
            : jdbcTemplate.queryForList(sql, contentType);
        List<Map<String, Object>> cards = new ArrayList<Map<String, Object>>();
        int rank = 1;
        for (Map<String, Object> row : rows)
        {
            cards.add(toAppCard(row, rank++));
        }
        return cards;
    }

    private Map<String, Object> buildBoard(String name, String metric)
    {
        List<Map<String, Object>> cards = selectPublicCards(metric, 18);
        Map<String, Object> board = new LinkedHashMap<String, Object>();
        board.put("name", name);
        board.put("podium_cards", cards.subList(0, Math.min(3, cards.size())));
        board.put("rank_list", cards);
        board.put("upcoming_cards", cards.subList(0, Math.min(4, cards.size())));
        return board;
    }

    private Map<String, Object> buildCategoryPayload(String name, String contentType)
    {
        List<Map<String, Object>> categories = listPublicCategories(contentType);
        List<Map<String, Object>> cards = selectPublicCardsByContentType(contentType, 0);
        int totalCount = countPublishedContent(contentType, null);
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("name", name);
        payload.put("type", contentType);
        payload.put("total_count", Integer.valueOf(totalCount));
        payload.put("categories", buildCategoryNav(categories, contentType, totalCount));
        payload.put("items", cards);
        payload.put("groups", buildGroupedCards(cards));
        return payload;
    }

    private int countPublishedContent(String contentType, Object categoryId)
    {
        if (categoryId == null)
        {
            Integer count = jdbcTemplate.queryForObject("select count(1) from gk_app_content where publish_status = 'published' and content_type = ?", Integer.class, contentType);
            return count == null ? 0 : count.intValue();
        }
        Integer count = jdbcTemplate.queryForObject("select count(1) from gk_app_content where publish_status = 'published' and content_type = ? and category_id = ?", Integer.class, contentType, categoryId);
        return count == null ? 0 : count.intValue();
    }

    private int countPublishedContentByCategoryName(String contentType, String categoryName)
    {
        if (StringUtils.isBlank(categoryName))
        {
            return 0;
        }
        Integer count = jdbcTemplate.queryForObject("select count(1) from gk_app_content where publish_status = 'published' and content_type = ? and category_name = ?", Integer.class, contentType, categoryName);
        return count == null ? 0 : count.intValue();
    }

    private List<Map<String, Object>> buildHomeHeroSlides(List<Map<String, Object>> fallbackCards)
    {
        List<Map<String, Object>> slides = buildAppHeroSlides();
        Set<String> seen = new LinkedHashSet<String>();
        for (Map<String, Object> slide : slides)
        {
            String key = slide.get("game_id") == null ? "banner:" + string(slide.get("id")) : "game:" + string(slide.get("game_id"));
            if (StringUtils.isNotBlank(key))
            {
                seen.add(key);
            }
        }
        for (Map<String, Object> card : fallbackCards)
        {
            if (slides.size() >= 3)
            {
                break;
            }
            String key = "game:" + string(card.get("game_id"));
            if (seen.contains(key))
            {
                continue;
            }
            Map<String, Object> slide = new LinkedHashMap<String, Object>();
            slide.put("id", "content-" + string(card.get("id")));
            slide.put("game_id", card.get("game_id"));
            slide.put("title", card.get("title"));
            slide.put("summary", card.get("summary"));
            slide.put("label", card.get("category"));
            slide.put("image", card.get("image"));
            slide.put("theme", "primary");
            slide.put("cta", "立即下载");
            slide.put("source_type", "content");
            slides.add(slide);
            seen.add(key);
        }
        return slides;
    }

    private List<Map<String, Object>> buildAppHeroSlides()
    {
        ensureAppBannerTable();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select b.*, c.content_name linked_content_name, c.summary linked_summary, c.cover_url linked_cover_url, c.icon_url linked_icon_url, c.category_name linked_category_name "
                + "from gk_app_banner b left join gk_app_content c on c.content_id = b.linked_content_id "
                + "where b.status = '0' and (b.active_from is null or b.active_from <= now()) and (b.active_to is null or b.active_to >= now()) "
                + "order by case when b.linked_content_id is null then 1 else 0 end, b.sort_order asc, b.banner_id desc limit 3");
        List<Map<String, Object>> slides = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows)
        {
            Map<String, Object> slide = toAppBannerSlide(row);
            if (slide != null)
            {
                slides.add(slide);
            }
        }
        return slides;
    }

    private Map<String, Object> toAppBannerSlide(Map<String, Object> row)
    {
        String image = firstNonBlank(string(row.get("image_url")), string(row.get("linked_cover_url")), string(row.get("linked_icon_url")));
        if (StringUtils.isBlank(image))
        {
            return null;
        }
        Map<String, Object> slide = new LinkedHashMap<String, Object>();
        slide.put("id", "app-banner-" + string(row.get("banner_id")));
        slide.put("game_id", row.get("linked_content_id"));
        slide.put("title", firstNonBlank(string(row.get("banner_title")), string(row.get("linked_content_name")), "果壳推荐"));
        slide.put("summary", firstNonBlank(string(row.get("banner_summary")), string(row.get("linked_summary")), ""));
        slide.put("label", firstNonBlank(string(row.get("banner_label")), string(row.get("linked_category_name")), "APP推荐"));
        slide.put("image", image);
        slide.put("theme", "secondary".equalsIgnoreCase(string(row.get("theme_name"))) ? "secondary" : "primary");
        slide.put("cta", firstNonBlank(string(row.get("button_text")), "查看详情"));
        slide.put("target_url", string(row.get("target_url")));
        slide.put("source_type", firstNonBlank(string(row.get("source_type")), "content"));
        return slide;
    }

    private List<Map<String, Object>> buildRemoteHeroSlides()
    {
        ensureRemoteBannerTable();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select banner_id, banner_title, banner_label, banner_summary, image_url, target_url, button_text, theme_name, source_type, linked_game_id "
                + "from gk_remote_banner where status = '0' and (active_from is null or active_from <= now()) and (active_to is null or active_to >= now()) "
                + "order by sort_order asc, banner_id desc limit 3");
        List<Map<String, Object>> slides = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows)
        {
            Map<String, Object> slide = toRemoteHeroSlide(row);
            if (slide != null)
            {
                slides.add(slide);
            }
        }
        return slides;
    }

    private Map<String, Object> toRemoteHeroSlide(Map<String, Object> row)
    {
        String title = string(row.get("banner_title"));
        String image = string(row.get("image_url"));
        Long linkedGameId = longValue(row.get("linked_game_id"));
        Map<String, Object> linkedCard = linkedGameId == null ? null : findPublishedCard(linkedGameId);
        if (StringUtils.isBlank(image) && linkedCard != null)
        {
            image = string(linkedCard.get("image"));
        }
        if (StringUtils.isBlank(image))
        {
            return null;
        }
        Map<String, Object> slide = new LinkedHashMap<String, Object>();
        slide.put("id", "banner-" + string(row.get("banner_id")));
        slide.put("game_id", linkedCard == null ? null : linkedCard.get("game_id"));
        slide.put("title", firstNonBlank(title, linkedCard == null ? "果壳推荐" : string(linkedCard.get("title"))));
        slide.put("summary", firstNonBlank(string(row.get("banner_summary")), linkedCard == null ? "" : string(linkedCard.get("summary"))));
        slide.put("label", firstNonBlank(string(row.get("banner_label")), linkedCard == null ? "运营推荐" : string(linkedCard.get("category"))));
        slide.put("image", image);
        slide.put("theme", "secondary".equalsIgnoreCase(string(row.get("theme_name"))) ? "secondary" : "primary");
        slide.put("cta", firstNonBlank(string(row.get("button_text")), "查看详情"));
        slide.put("target_url", string(row.get("target_url")));
        slide.put("source_type", firstNonBlank(string(row.get("source_type")), "custom"));
        return slide;
    }

    private List<Map<String, Object>> toAppBannerRows(List<Map<String, Object>> rows)
    {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows)
        {
            result.add(toAppBannerRow(row));
        }
        return result;
    }

    private Map<String, Object> toAppBannerRow(Map<String, Object> row)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("bannerId", row.get("banner_id"));
        item.put("bannerTitle", row.get("banner_title"));
        item.put("bannerLabel", row.get("banner_label"));
        item.put("bannerSummary", row.get("banner_summary"));
        item.put("imageUrl", firstNonBlank(string(row.get("image_url")), string(row.get("linked_cover_url")), string(row.get("linked_icon_url"))));
        item.put("imageSourceType", row.get("image_source_type"));
        item.put("targetUrl", row.get("target_url"));
        item.put("buttonText", row.get("button_text"));
        item.put("themeName", row.get("theme_name"));
        item.put("sourceType", row.get("source_type"));
        item.put("linkedGameId", row.get("linked_content_id"));
        item.put("linkedContentName", row.get("linked_content_name"));
        item.put("activeFrom", row.get("active_from"));
        item.put("activeTo", row.get("active_to"));
        item.put("status", row.get("status"));
        item.put("sortOrder", row.get("sort_order"));
        item.put("remark", row.get("remark"));
        return item;
    }

    private Map<String, Object> findPublishedCard(Long contentId)
    {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select c.*, coalesce(s.view_count,0) view_count, coalesce(s.download_count,0) download_count, coalesce(s.favorite_count,0) favorite_count from gk_app_content c left join gk_app_content_stat s on s.content_id = c.content_id where c.publish_status = 'published' and c.content_id = ? limit 1", contentId);
        return rows.isEmpty() ? null : toAppCard(rows.get(0));
    }

    private List<Map<String, Object>> buildCategoryNav(List<Map<String, Object>> categories, String contentType, int totalCount)
    {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        Map<String, Object> all = new LinkedHashMap<String, Object>();
        all.put("id", Long.valueOf(0L));
        all.put("title", "全部");
        all.put("name", "全部");
        all.put("type", contentType);
        all.put("count", Integer.valueOf(totalCount));
        result.add(all);
        Set<String> seen = new LinkedHashSet<String>();
        for (Map<String, Object> category : categories)
        {
            String name = string(category.get("name"));
            if (StringUtils.isBlank(name) || seen.contains(name))
            {
                continue;
            }
            seen.add(name);
            Map<String, Object> item = new LinkedHashMap<String, Object>(category);
            item.put("count", Integer.valueOf(countPublishedContentByCategoryName(contentType, name)));
            result.add(item);
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select category_name, count(1) content_count from gk_app_content where publish_status = 'published' and content_type = ? and category_name <> '' group by category_name order by content_count desc, category_name asc limit 20", contentType);
        for (Map<String, Object> row : rows)
        {
            String category = string(row.get("category_name"));
            if (StringUtils.isBlank(category) || seen.contains(category))
            {
                continue;
            }
            seen.add(category);
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", "dynamic-" + category);
            item.put("title", category);
            item.put("name", category);
            item.put("type", contentType);
            item.put("count", intValue(row.get("content_count"), 0));
            result.add(item);
        }
        return result;
    }

    private int countCardsByCategory(List<Map<String, Object>> cards, String categoryName)
    {
        int count = 0;
        for (Map<String, Object> card : cards)
        {
            if (StringUtils.equals(categoryName, string(card.get("category"))))
            {
                count++;
            }
        }
        return count;
    }

    private Map<String, Object> toAppDetail(Map<String, Object> row)
    {
        Map<String, Object> item = toAppCard(row);
        Long id = longValue(row.get("content_id"));
        item.put("summary", string(row.get("summary")));
        item.put("description", string(row.get("description")));
        item.put("version", string(row.get("version_name")));
        item.put("package_name", string(row.get("package_name")));
        item.put("download_url", "/api/app/content/" + id + "/download/");
        item.put("direct_download_url", string(row.get("apk_download_url")));
        item.put("download_provider", string(row.get("download_provider")));
        item.put("screenshots", filterScreenshotImages(splitLines(string(row.get("screenshot_urls_text"))), string(row.get("icon_url"))));
        item.put("tags", splitTags(firstNonBlank(string(row.get("tag_text")), string(row.get("category_name")))));
        item.put("view_count", maxLong(row.get("view_count"), row.get("source_heat_count")));
        item.put("download_count", longValue(row.get("download_count")) == null ? Long.valueOf(0L) : longValue(row.get("download_count")));
        item.put("favorite_count", longValue(row.get("favorite_count")) == null ? Long.valueOf(0L) : longValue(row.get("favorite_count")));
        item.put("source_like_count", longValue(row.get("source_like_count")) == null ? Long.valueOf(0L) : longValue(row.get("source_like_count")));
        item.put("source_heat_count", longValue(row.get("source_heat_count")) == null ? Long.valueOf(0L) : longValue(row.get("source_heat_count")));
        item.put("is_favorited", Boolean.FALSE);
        item.put("library_status", "");
        return item;
    }

    private Map<String, Object> toAppCard(Map<String, Object> row)
    {
        return toAppCard(row, 0);
    }

    private Map<String, Object> toAppCard(Map<String, Object> row, int rank)
    {
        Long id = longValue(row.get("content_id"));
        String title = string(row.get("content_name"));
        String category = string(row.get("category_name"));
        String contentType = string(row.get("content_type"));
        String image = "mobile_app".equals(contentType)
            ? firstNonBlank(string(row.get("icon_url")), string(row.get("cover_url")))
            : firstNonBlank(string(row.get("cover_url")), string(row.get("icon_url")));
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", id);
        item.put("game_id", id);
        item.put("rank", rank > 0 ? String.format("%02d", rank) : Integer.valueOf(0));
        item.put("title", title);
        item.put("label", category);
        item.put("summary", firstNonBlank(string(row.get("summary")), category));
        item.put("subtitle", firstNonBlank(string(row.get("summary")), category));
        item.put("cta", "立即下载");
        item.put("theme", "primary");
        item.put("image", image);
        item.put("icon", firstNonBlank(string(row.get("icon_url")), image));
        item.put("cover_url", image);
        item.put("icon_url", firstNonBlank(string(row.get("icon_url")), image));
        item.put("category", category);
        item.put("genre", category);
        item.put("badge", category);
        item.put("category_tags", splitTags(firstNonBlank(string(row.get("tag_text")), category)));
        Long heatCount = maxLong(row.get("view_count"), row.get("source_heat_count"));
        Long ratingCount = maxLong(row.get("favorite_count"), row.get("source_like_count"));
        item.put("players", numberText(row.get("download_count"), "次下载"));
        item.put("trending", numberText(heatCount, "热度"));
        item.put("heat_count", heatCount);
        item.put("rating", scoreText(row.get("score_value")));
        item.put("rating_count", ratingCount);
        item.put("favorite_count", longValue(row.get("favorite_count")) == null ? Long.valueOf(0L) : longValue(row.get("favorite_count")));
        item.put("source_like_count", longValue(row.get("source_like_count")) == null ? Long.valueOf(0L) : longValue(row.get("source_like_count")));
        item.put("source_heat_count", longValue(row.get("source_heat_count")) == null ? Long.valueOf(0L) : longValue(row.get("source_heat_count")));
        item.put("search_count", longValue(row.get("search_count")) == null ? Long.valueOf(0L) : longValue(row.get("search_count")));
        item.put("updated_at", row.get("update_time"));
        item.put("meta", category);
        item.put("provider", string(row.get("source_site")));
        item.put("button", "下载");
        item.put("buttonTone", "primary");
        item.put("type", rank == 1 ? "champion" : (rank == 2 ? "silver" : "bronze"));
        item.put("size", string(row.get("file_size_text")));
        item.put("version", string(row.get("version_name")));
        item.put("accentA", rank <= 3 ? "#f4b63f" : "#00c0aa");
        item.put("accentB", rank % 2 == 0 ? "#7de4ee" : "#5fd0ff");
        item.put("metaPrimary", string(row.get("file_size_text")));
        item.put("metaSecondary", category);
        item.put("pillA", category);
        item.put("pillB", string(row.get("version_name")));
        item.put("similar", category);
        return item;
    }

    private List<Map<String, Object>> buildGroupedCards(List<Map<String, Object>> cards)
    {
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<String, List<Map<String, Object>>>();
        for (Map<String, Object> card : cards)
        {
            String category = string(card.get("category"));
            grouped.computeIfAbsent(category, key -> new ArrayList<Map<String, Object>>()).add(card);
        }
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        Map<String, Object> all = new LinkedHashMap<String, Object>();
        all.put("category", "全部");
        all.put("items", cards);
        result.add(all);
        for (Map.Entry<String, List<Map<String, Object>>> entry : grouped.entrySet())
        {
            Map<String, Object> group = new LinkedHashMap<String, Object>();
            group.put("category", entry.getKey());
            group.put("items", entry.getValue());
            result.add(group);
        }
        return result;
    }

    private List<Map<String, Object>> listPublicCategories()
    {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select category_id, category_name, content_type from gk_app_category where status = '0' order by case when content_type = 'mobile_game' then 0 when content_type = 'mobile_app' then 1 else 2 end asc, sort_order asc, category_id asc limit 30");
        return mapCategoryRows(rows);
    }

    private List<Map<String, Object>> listPublicCategories(String contentType)
    {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select category_id, category_name, content_type from gk_app_category where status = '0' and content_type = ? order by sort_order asc, category_id asc limit 60", contentType);
        return mapCategoryRows(rows);
    }

    private List<Map<String, Object>> mapCategoryRows(List<Map<String, Object>> rows)
    {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows)
        {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", row.get("category_id"));
            item.put("title", row.get("category_name"));
            item.put("name", row.get("category_name"));
            item.put("type", row.get("content_type"));
            item.put("image", resolveCategoryCover(row.get("category_id")));
            result.add(item);
        }
        return result;
    }

    private String resolveCategoryCover(Object categoryIdValue)
    {
        Long categoryId = longValue(categoryIdValue);
        if (categoryId == null)
        {
            return "";
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select c.cover_url, c.icon_url from gk_app_content c left join gk_app_content_stat s on s.content_id = c.content_id where c.publish_status = 'published' and c.category_id = ? order by coalesce(s.search_count,0) desc, coalesce(s.view_count,0) desc, c.sort_order asc, c.content_id desc limit 1", categoryId);
        if (rows.isEmpty())
        {
            return "";
        }
        Map<String, Object> row = rows.get(0);
        return firstNonBlank(string(row.get("cover_url")), string(row.get("icon_url")));
    }

    private List<String> categoryNames(List<Map<String, Object>> categories)
    {
        List<String> names = new ArrayList<String>();
        names.add("全部");
        for (Map<String, Object> category : categories)
        {
            String name = string(category.get("name"));
            if (StringUtils.isNotBlank(name) && !names.contains(name))
            {
                names.add(name);
            }
        }
        return names;
    }

    private void incrementStat(Long contentId, String countColumn, String timeColumn)
    {
        jdbcTemplate.update("insert into gk_app_content_stat (content_id, " + countColumn + ", " + timeColumn + ", create_time, update_time) values (?, 1, now(), now(), now()) on duplicate key update " + countColumn + " = " + countColumn + " + 1, " + timeColumn + " = now(), update_time = now()", contentId);
    }

    private void recordSearchHit(Long contentId)
    {
        if (contentId == null)
        {
            return;
        }
        incrementStat(contentId, "search_count", "last_search_at");
    }

    private int countMessageItems()
    {
        ensureRankMessageTable();
        Integer total = jdbcTemplate.queryForObject(
            "select count(1) from " + TABLE_H5_RANK_MESSAGES + " where enabled = 1",
            Integer.class);
        return total == null ? 0 : total.intValue();
    }

    private List<Map<String, Object>> buildMessageItems(int limit)
    {
        return buildMessageItems(limit, 0);
    }

    private List<Map<String, Object>> buildMessageItems(int limit, int offset)
    {
        ensureRankMessageTable();
        int safeLimit = limit <= 0 ? 5 : limit;
        int safeOffset = Math.max(0, offset);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select id, title, content, author, reply, reply_author, enabled, "
                + "date_format(created_at, '%Y-%m-%d %H:%i:%s') as created_at, "
                + "date_format(reply_at, '%Y-%m-%d %H:%i:%s') as reply_at "
                + "from " + TABLE_H5_RANK_MESSAGES + " where enabled = 1 order by created_at desc, id desc limit ? offset ?",
            Integer.valueOf(safeLimit), Integer.valueOf(safeOffset));
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows)
        {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", string(row.get("id")));
            item.put("title", firstNonBlank(string(row.get("title")), "留言"));
            item.put("content", string(row.get("content")));
            item.put("author", firstNonBlank(string(row.get("author")), "果壳玩家"));
            item.put("time", string(row.get("created_at")));
            item.put("reply", string(row.get("reply")));
            item.put("reply_author", firstNonBlank(string(row.get("reply_author")), "果壳运营"));
            item.put("reply_time", string(row.get("reply_at")));
            items.add(item);
        }
        return items;
    }

    private List<Map<String, Object>> buildMessageTopics()
    {
        List<Map<String, Object>> topics = new ArrayList<Map<String, Object>>();
        topics.add(buildMessageTopic("资源求补", "想要的游戏或软件"));
        topics.add(buildMessageTopic("下载反馈", "链接失效、安装异常"));
        topics.add(buildMessageTopic("功能建议", "体验优化和新功能"));
        topics.add(buildMessageTopic("其他留言", "和果壳说几句"));
        return topics;
    }

    private Map<String, Object> buildMessageTopic(String title, String desc)
    {
        Map<String, Object> topic = new LinkedHashMap<String, Object>();
        topic.put("title", title);
        topic.put("desc", desc);
        return topic;
    }

    private boolean isFavorited(Long userId, Long contentId)
    {
        Integer count = jdbcTemplate.queryForObject("select count(1) from gk_app_content_favorite where user_id = ? and content_id = ?", Integer.class, userId, contentId);
        return count != null && count.intValue() > 0;
    }

    private void syncFavoriteCount(Long contentId)
    {
        Integer count = jdbcTemplate.queryForObject("select count(1) from gk_app_content_favorite where content_id = ?", Integer.class, contentId);
        jdbcTemplate.update("insert into gk_app_content_stat (content_id, favorite_count, create_time, update_time) values (?, ?, now(), now()) on duplicate key update favorite_count = ?, update_time = now()",
            contentId, count == null ? Integer.valueOf(0) : count, count == null ? Integer.valueOf(0) : count);
    }

    private void ensureRankMessageTable()
    {
        jdbcTemplate.execute("create table if not exists " + TABLE_H5_RANK_MESSAGES + " ("
            + "id varchar(64) not null primary key,"
            + "title varchar(64) not null,"
            + "content varchar(255) not null,"
            + "author varchar(64) default '',"
            + "reply varchar(255) default '',"
            + "reply_author varchar(64) default '',"
            + "enabled tinyint(1) not null default 1,"
            + "created_at datetime not null,"
            + "reply_at datetime null,"
            + "update_by varchar(64) default '',"
            + "update_time datetime null"
            + ") engine=InnoDB default charset=utf8mb4 collate=utf8mb4_general_ci");
    }

    private void ensureRemoteBannerTable()
    {
        jdbcTemplate.execute("create table if not exists gk_remote_banner ("
            + "banner_id bigint not null auto_increment primary key,"
            + "banner_title varchar(100) default '',"
            + "banner_label varchar(40) default '',"
            + "banner_summary varchar(255) default '',"
            + "image_url varchar(500) default '',"
            + "image_source_type varchar(20) default 'remote',"
            + "target_url varchar(500) default '',"
            + "button_text varchar(30) default '查看详情',"
            + "theme_name varchar(30) default 'primary',"
            + "source_type varchar(30) default 'custom',"
            + "linked_game_id bigint default null,"
            + "active_from datetime null,"
            + "active_to datetime null,"
            + "status char(1) not null default '0',"
            + "sort_order int not null default 0,"
            + "create_by varchar(64) default '',"
            + "create_time datetime null,"
            + "update_by varchar(64) default '',"
            + "update_time datetime null,"
            + "remark varchar(500) default '',"
            + "key idx_gk_remote_banner_status (status),"
            + "key idx_gk_remote_banner_time (active_from, active_to),"
            + "key idx_gk_remote_banner_sort (sort_order)"
            + ") engine=InnoDB default charset=utf8mb4 collate=utf8mb4_general_ci");
    }

    private void ensureAppBannerTable()
    {
        jdbcTemplate.execute("create table if not exists gk_app_banner ("
            + "banner_id bigint not null auto_increment primary key,"
            + "banner_title varchar(100) default '',"
            + "banner_label varchar(40) default '',"
            + "banner_summary varchar(255) default '',"
            + "image_url varchar(500) default '',"
            + "image_source_type varchar(20) default 'remote',"
            + "target_url varchar(500) default '',"
            + "button_text varchar(30) default '查看详情',"
            + "theme_name varchar(30) default 'primary',"
            + "source_type varchar(30) default 'content',"
            + "linked_content_id bigint default null,"
            + "active_from datetime null,"
            + "active_to datetime null,"
            + "status char(1) not null default '0',"
            + "sort_order int not null default 0,"
            + "create_by varchar(64) default '',"
            + "create_time datetime null,"
            + "update_by varchar(64) default '',"
            + "update_time datetime null,"
            + "remark varchar(500) default '',"
            + "key idx_gk_app_banner_status (status),"
            + "key idx_gk_app_banner_time (active_from, active_to),"
            + "key idx_gk_app_banner_sort (sort_order),"
            + "key idx_gk_app_banner_content (linked_content_id)"
            + ") engine=InnoDB default charset=utf8mb4 collate=utf8mb4_general_ci");
        ensureColumn("gk_app_banner", "banner_title", "varchar(100) default ''");
        ensureColumn("gk_app_banner", "banner_label", "varchar(40) default ''");
        ensureColumn("gk_app_banner", "banner_summary", "varchar(255) default ''");
        ensureColumn("gk_app_banner", "image_url", "varchar(500) default ''");
        ensureColumn("gk_app_banner", "image_source_type", "varchar(20) default 'remote'");
        ensureColumn("gk_app_banner", "target_url", "varchar(500) default ''");
        ensureColumn("gk_app_banner", "button_text", "varchar(30) default ''");
        ensureColumn("gk_app_banner", "theme_name", "varchar(30) default 'primary'");
        ensureColumn("gk_app_banner", "source_type", "varchar(30) default 'content'");
        ensureColumn("gk_app_banner", "linked_content_id", "bigint default null");
        ensureColumn("gk_app_banner", "active_from", "datetime null");
        ensureColumn("gk_app_banner", "active_to", "datetime null");
        ensureColumn("gk_app_banner", "status", "char(1) not null default '0'");
        ensureColumn("gk_app_banner", "sort_order", "int not null default 0");
        ensureColumn("gk_app_banner", "create_by", "varchar(64) default ''");
        ensureColumn("gk_app_banner", "create_time", "datetime null");
        ensureColumn("gk_app_banner", "update_by", "varchar(64) default ''");
        ensureColumn("gk_app_banner", "update_time", "datetime null");
        ensureColumn("gk_app_banner", "remark", "varchar(500) default ''");
    }

    private int countBySourceUrl(String sourceUrl)
    {
        if (StringUtils.isBlank(sourceUrl))
        {
            return 0;
        }
        Integer count = jdbcTemplate.queryForObject("select count(1) from gk_app_content where source_url = ?", Integer.class, sourceUrl);
        return count == null ? 0 : count.intValue();
    }

    private Long findIdBySourceUrl(String sourceUrl)
    {
        if (StringUtils.isBlank(sourceUrl))
        {
            return null;
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select content_id from gk_app_content where source_url = ? limit 1", sourceUrl);
        return rows.isEmpty() ? null : longValue(rows.get(0).get("content_id"));
    }

    private Long resolveCategoryId(String categoryName, String contentType)
    {
        if (StringUtils.isBlank(categoryName))
        {
            return null;
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select category_id from gk_app_category where content_type = ? and category_name = ? limit 1", contentType, categoryName);
        if (!rows.isEmpty())
        {
            return longValue(rows.get(0).get("category_id"));
        }
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("insert into gk_app_category (category_name, content_type, sort_order, status, create_by, create_time, update_by, update_time) values (?, ?, 99, '0', 'scraper', now(), 'scraper', now())", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, categoryName);
            ps.setString(2, contentType);
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().longValue();
    }

    private String resolveCategoryName(Long categoryId, String fallback)
    {
        if (categoryId == null)
        {
            return fallback;
        }
        Map<String, Object> row = getCategory(categoryId);
        return row == null ? fallback : string(row.get("category_name"));
    }

    private String normalizeListUrl(String sourceKey, String listPageUrl, Integer pageNo)
    {
        String url = StringUtils.trimToEmpty(listPageUrl);
        if (StringUtils.isBlank(url))
        {
            if ("wankr".equals(sourceKey))
            {
                url = "https://www.wankr.com.cn/gamecenter/0-1-1.html";
            }
            else if ("doyo".equals(sourceKey))
            {
                url = "https://www.doyo.cn/game/0-1-3.html";
            }
            else if ("ghxi".equals(sourceKey))
            {
                url = "https://www.ghxi.com/category/all/android";
            }
            else
            {
                url = "https://www.87g.com/youxi/g-33-2-0-0-0-1.html";
            }
        }
        if (pageNo == null || pageNo.intValue() <= 1)
        {
            return url;
        }
        if ("wankr".equals(sourceKey))
        {
            return url.replaceAll("/0-1-\\d+\\.html$", "/0-1-" + pageNo + ".html");
        }
        if ("doyo".equals(sourceKey))
        {
            return url.replaceAll("/0-\\d+-([0-9]+)\\.html$", "/0-" + pageNo + "-$1.html");
        }
        if ("ghxi".equals(sourceKey))
        {
            return url.replaceAll("/page/\\d+/?$", "").replaceAll("/+$", "") + "/page/" + pageNo + "/";
        }
        return url.replaceAll("-\\d+\\.html$", "-" + pageNo + ".html");
    }

    private String detectSourceKey(String url)
    {
        String lower = StringUtils.defaultString(url).toLowerCase(Locale.ROOT);
        if (lower.contains("wankr.com"))
        {
            return "wankr";
        }
        if (lower.contains("doyo.cn"))
        {
            return "doyo";
        }
        if (lower.contains("ghxi.com"))
        {
            return "ghxi";
        }
        return "87g";
    }

    private String absoluteUrl(String base, String href)
    {
        try
        {
            if (StringUtils.isBlank(href))
            {
                return "";
            }
            String decoded = href.trim();
            if (decoded.startsWith("//"))
            {
                return "https:" + decoded;
            }
            return new URL(new URL(base), decoded).toExternalForm();
        }
        catch (Exception ignored)
        {
            return href;
        }
    }

    private String cleanHtml(String value)
    {
        if (value == null)
        {
            return "";
        }
        String text = value.replaceAll("<script[\\s\\S]*?</script>", " ")
            .replaceAll("<style[\\s\\S]*?</style>", " ")
            .replaceAll("<[^>]+>", " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replaceAll("\\s+", " ")
            .trim();
        try
        {
            return URLDecoder.decode(text, StandardCharsets.UTF_8.name()).trim();
        }
        catch (Exception ignored)
        {
            return text;
        }
    }

    private String unescapeHtml(String value)
    {
        return StringUtils.defaultString(value)
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&apos;", "'")
            .trim();
    }

    private String normalizeCategory(String raw)
    {
        String text = cleanHtml(raw);
        String lower = text.toLowerCase(Locale.ROOT);
        if (StringUtils.isBlank(text))
        {
            return "休闲益智";
        }
        if (containsAny(lower, "galgame", " gal ", "slg", "r18", "18禁", "18+", "成人", "适合18岁", "绅士", "黄油", "冷狐", "野球拳", "触摸", "催眠", "女角色", "女主互动", "电车", "后辈", "视觉小说", "恋爱模拟", "拔作"))
        {
            return "成人游戏";
        }
        if (containsAny(lower, "steam移植", "steam 移植", "steam"))
        {
            return "steam移植";
        }
        if (containsAny(text, "枪", "射击", "狙击", "弹幕", "吃鸡", "战场", "枪战", "炮"))
        {
            return "枪战射击";
        }
        if (containsAny(text, "动作", "格斗", "格斗", "搏击", "横版", "闯关动作"))
        {
            return "动作格斗";
        }
        if (containsAny(text, "策略", "塔防", "战争", "军事", "三国", "国战", "攻城", "自走棋"))
        {
            return "战争策略";
        }
        if (containsAny(text, "卡牌", "棋牌", "牌", "炉石"))
        {
            return "卡牌对战";
        }
        if (containsAny(text, "音乐", "节奏", "舞蹈", "音游"))
        {
            return "音乐舞蹈";
        }
        if (containsAny(text, "模拟", "经营", "养成", "放置", "建设", "换装", "农场", "餐厅", "城市"))
        {
            return "模拟经营";
        }
        if (containsAny(text, "体育", "足球", "篮球", "赛车", "竞速", "跑酷", "运动", "网球", "台球"))
        {
            return "体育竞技";
        }
        if (containsAny(text, "冒险", "解谜", "密室", "逃脱", "恐怖", "探索", "剧情"))
        {
            return "冒险解谜";
        }
        if (containsAny(text, "角色", "rpg", "RPG", "二次元", "仙侠", "传奇", "魔幻", "武侠"))
        {
            return "角色扮演";
        }
        return "休闲益智";
    }

    private String normalizeAppCategory(String raw)
    {
        String text = cleanHtml(raw);
        String lower = text.toLowerCase(Locale.ROOT);
        if (StringUtils.isBlank(text))
        {
            return "系统相关";
        }
        if (containsAny(lower, "xposed", "lsposed", "magisk", "root", "模块", "zygisk"))
        {
            return "xposed";
        }
        if (containsAny(text, "下载", "上传", "网盘", "传输", "BT", "磁力", "迅雷", "夸克", "云盘", "文件传输"))
        {
            return "上传下载";
        }
        if (containsAny(text, "办公", "文档", "笔记", "表格", "PDF", "扫描", "便签", "效率", "日程", "邮箱"))
        {
            return "办公开发";
        }
        if (containsAny(text, "压缩", "解压", "归档", "zip", "rar", "7z"))
        {
            return "压缩解压";
        }
        if (containsAny(text, "图像", "影音", "媒体", "播放", "视频", "音乐", "相册", "图片", "剪辑", "壁纸引擎"))
        {
            return "图像影音";
        }
        if (containsAny(text, "相机", "拍照", "摄影", "摄像", "照片", "修图", "美颜"))
        {
            return "照相摄像";
        }
        if (containsAny(text, "阅读", "小说", "漫画", "书", "RSS", "资讯"))
        {
            return "手机阅读";
        }
        if (containsAny(text, "教育", "教学", "学习", "词典", "翻译", "英语", "题库", "课程"))
        {
            return "教育教学";
        }
        if (containsAny(text, "生活", "记账", "天气", "地图", "出行", "健康", "运动", "购物", "外卖"))
        {
            return "生活相关";
        }
        if (containsAny(text, "社交", "聊天", "微博", "QQ", "微信", "社区", "论坛", "娱乐"))
        {
            return "社交娱乐";
        }
        if (containsAny(text, "美化", "主题", "图标", "字体", "壁纸", "桌面小组件"))
        {
            return "美化软件";
        }
        if (containsAny(text, "设计", "开发", "绘图", "原型", "代码", "IDE"))
        {
            return "设计开发";
        }
        if (containsAny(text, "桌面", "启动器", "launcher", "小组件", "状态栏"))
        {
            return "安卓桌面";
        }
        if (containsAny(text, "市场", "商店", "应用市场", "安装器", "安装包"))
        {
            return "应用市场";
        }
        if (containsAny(text, "编程", "调试", "ADB", "终端", "抓包", "日志", "网络工具", "端口"))
        {
            return "编程调试";
        }
        if (containsAny(text, "浏览器", "browser", "网页", "webview"))
        {
            return "浏览器";
        }
        if (containsAny(text, "游戏", "手游", "模拟器"))
        {
            return "手机游戏";
        }
        if (containsAny(text, "系统", "工具", "清理", "管理", "权限", "网络", "文件", "备份", "密码", "安全", "空壳", "控制"))
        {
            return "系统相关";
        }
        for (String[] item : APP_CATEGORIES)
        {
            if (item.length > 0 && text.contains(item[0]))
            {
                return item[0];
            }
        }
        return "系统相关";
    }

    private String cleanGhxiTitle(String title)
    {
        String text = cleanHtml(title).replaceFirst("^Android\\s+", "").replaceFirst("\\s*-\\s*果核剥壳$", "").trim();
        return StringUtils.abbreviate(text, 150);
    }

    private String extractVersionName(String text)
    {
        String version = firstRegexGroup(text, "(?i)\\b(?:v|version)?\\s*(\\d+(?:\\.\\d+){1,5}[\\w.-]*)");
        return StringUtils.isBlank(version) ? "" : "v" + version.replaceFirst("^[vV]", "");
    }

    private Long parseCountText(String value)
    {
        String text = cleanHtml(value).replace(",", "").trim();
        if (StringUtils.isBlank(text))
        {
            return Long.valueOf(0L);
        }
        try
        {
            double number = Double.parseDouble(text.replaceAll("[^0-9.]", ""));
            if (text.toLowerCase(Locale.ROOT).contains("k"))
            {
                number = number * 1000D;
            }
            if (text.contains("万"))
            {
                number = number * 10000D;
            }
            return Long.valueOf(Math.round(number));
        }
        catch (Exception ignored)
        {
            return Long.valueOf(0L);
        }
    }

    private List<String> extractGhxiPublicDownloadUrls(String detailHtml)
    {
        List<String> urls = new ArrayList<String>();
        String block = sliceHtmlFromMarker(detailHtml, "下载链接", "vipdown-form");
        if (StringUtils.isBlank(block))
        {
            block = detailHtml;
        }
        Matcher matcher = GHXI_PUBLIC_DOWNLOAD_PATTERN.matcher(block);
        while (matcher.find() && urls.size() < 8)
        {
            String url = cleanHtml(matcher.group(0)).replace("&amp;", "&");
            if (StringUtils.isNotBlank(url) && !urls.contains(url))
            {
                urls.add(url);
            }
        }
        return urls;
    }

    private boolean isGhxiPublicDownloadUrl(String url)
    {
        return GHXI_PUBLIC_DOWNLOAD_PATTERN.matcher(StringUtils.defaultString(url)).find();
    }

    private String ghxiDownloadProvider(String url)
    {
        String lower = StringUtils.defaultString(url).toLowerCase(Locale.ROOT);
        if (lower.contains("pan.quark.cn"))
        {
            return "ghxi-quark";
        }
        if (lower.contains("pan.xunlei.com"))
        {
            return "ghxi-xunlei";
        }
        if (lower.contains("ct.ghpym.com"))
        {
            return "ghxi-ctfile";
        }
        if (lower.contains("github.com"))
        {
            return "ghxi-github";
        }
        return "ghxi-public";
    }

    private List<String> extractGhxiImages(String html, String sourceUrl, int limit)
    {
        List<String> images = new ArrayList<String>();
        String block = extractGhxiArticleImageBlockSafe(html);
        int max = Math.max(limit, 1);
        Matcher matcher = Pattern.compile("(?:data-original|data-src|src)=[\"']([^\"']+\\.(?:webp|png|jpe?g|avif)(?:\\?[^\"']*)?)[\"']", Pattern.CASE_INSENSITIVE).matcher(block);
        while (matcher.find() && images.size() < max)
        {
            String image = absoluteUrl(sourceUrl, matcher.group(1));
            String lower = StringUtils.defaultString(image).toLowerCase(Locale.ROOT);
            if (isContentImage(image) && !lower.contains("/lazy.png") && !lower.contains("/assets/images/lazy") && !images.contains(image))
            {
                images.add(image);
            }
        }
        return images;
    }

    private String extractGhxiArticleImageBlockSafe(String html)
    {
        String source = StringUtils.defaultString(html);
        String block = firstNonBlank(
            sliceHtmlFromMarker(source, "class=\"entry-content", "<h2>下载链接</h2>"),
            sliceHtmlFromMarker(source, "class=\"entry-content", "下载链接"),
            sliceHtmlFromMarker(source, "class=\"entry-content", "vipdown-form"),
            sliceHtmlFromMarker(source, "class=\"entry\"", "<h2>下载链接</h2>"));
        if (StringUtils.isBlank(block))
        {
            block = extractGhxiArticleImageBlock(html);
        }
        String[] stopMarkers = {
            "下载链接", "vipdown-form", "entry-copyright", "comments-area", "post-related", "相关文章", "随机文章", "footer"
        };
        int end = block.length();
        for (String marker : stopMarkers)
        {
            int index = block.indexOf(marker);
            if (index > 0)
            {
                end = Math.min(end, index);
            }
        }
        return block.substring(0, end);
    }

    private String extractGhxiArticleImageBlock(String html)
    {
        String source = StringUtils.defaultString(html);
        String block = sliceHtmlFromMarker(source, "class=\"entry-content", "<h2>下载链接</h2>");
        if (StringUtils.isBlank(block))
        {
            block = sliceHtmlFromMarker(source, "class=\"entry-content", "下载链接");
        }
        if (StringUtils.isBlank(block))
        {
            block = sliceHtmlFromMarker(source, "class=\"entry\"", "<h2>下载链接</h2>");
        }
        if (StringUtils.isBlank(block))
        {
            block = source;
        }
        String[] stopMarkers = {
            "下载链接", "vipdown-form", "comments-area", "post-related", "相关文章", "随机文章", "footer"
        };
        int end = block.length();
        for (String marker : stopMarkers)
        {
            int index = block.indexOf(marker);
            if (index > 0)
            {
                end = Math.min(end, index);
            }
        }
        return block.substring(0, end);
    }

    private List<String> extractGhxiLinksFromHtml(String html)
    {
        List<String> urls = new ArrayList<String>();
        Matcher matcher = GHXI_HREF_PATTERN.matcher(StringUtils.defaultString(html).replace("&amp;", "&"));
        while (matcher.find() && urls.size() < 12)
        {
            String href = unescapeHtml(unescapeJson(matcher.group(1)));
            String label = cleanHtml(matcher.group(2));
            if (StringUtils.isBlank(href))
            {
                continue;
            }
            if (href.startsWith("http://") || href.startsWith("https://") || href.contains(".apk") || containsAny(label, "立即下载", "即将下载", "下载"))
            {
                addUniqueUrl(urls, href);
            }
        }
        addUniqueUrls(urls, extractGhxiDirectCandidates(html));
        return urls;
    }

    private String extractGhxiDownloadButtonUrl(String html, String pageUrl)
    {
        for (String url : extractGhxiLinksFromHtml(html))
        {
            String absolute = absoluteUrl(pageUrl, url);
            String lower = StringUtils.defaultString(absolute).toLowerCase(Locale.ROOT);
            if (StringUtils.isNotBlank(absolute)
                && !lower.contains("/login")
                && !lower.contains("help")
                && !lower.contains("yuque.com"))
            {
                return absolute;
            }
        }
        return "";
    }

    private boolean isAllowedGameCategory(String category)
    {
        for (String[] item : GAME_CATEGORIES)
        {
            if (item.length > 0 && item[0].equals(category))
            {
                return true;
            }
        }
        return false;
    }

    private String pickCategoryFromTags(String tags)
    {
        String normalized = normalizeCategory(tags);
        if (StringUtils.isNotBlank(normalized) && normalized.length() <= 8)
        {
            return normalized;
        }
        if (tags.contains("音乐") || tags.contains("节奏"))
        {
            return "音乐舞蹈";
        }
        if (tags.contains("卡牌") || tags.contains("棋牌"))
        {
            return "卡牌对战";
        }
        if (tags.contains("赛车") || tags.contains("竞速"))
        {
            return "体育竞技";
        }
        return "休闲益智";
    }

    private String normalizeTags(String tags, String category)
    {
        List<String> result = new ArrayList<String>();
        result.add(category);
        for (String tag : splitTags(cleanHtml(tags)))
        {
            String text = StringUtils.abbreviate(tag, 12);
            if (StringUtils.isNotBlank(text) && !result.contains(text) && result.size() < 5)
            {
                result.add(text);
            }
        }
        return StringUtils.join(result, " ");
    }

    private String cleanCategory(String value)
    {
        String text = cleanHtml(value).replaceAll(SIZE_PATTERN.pattern(), "").replaceAll("[0-9年月日\\-:/ ]+", "").trim();
        return text.length() > 12 ? text.substring(0, 12) : text;
    }

    private boolean looksLikeDetailLink(String href)
    {
        String lower = StringUtils.defaultString(href).toLowerCase(Locale.ROOT);
        return lower.contains("/game") || lower.contains("/youxi") || lower.contains("/shouyou") || lower.matches(".*\\d+\\.html.*");
    }

    private boolean isNoiseName(String name)
    {
        String lower = StringUtils.defaultString(name).toLowerCase(Locale.ROOT);
        return lower.contains("首页") || lower.contains("分类") || lower.contains("下载") || lower.contains("更多") || lower.contains("排行榜");
    }

    private boolean isBlockedMobileItem(String name, String context)
    {
        String text = (StringUtils.defaultString(name) + " " + StringUtils.defaultString(context)).toLowerCase(Locale.ROOT);
        String[] blocked = {"首页", "排行榜", "分类", "合集", "专题", "资讯", "攻略", "新闻", "预约", "暂无下载", "暂未上线"};
        for (String word : blocked)
        {
            if (text.contains(word.toLowerCase(Locale.ROOT)))
            {
                return true;
            }
        }
        return isNoiseName(name);
    }

    private boolean isBlockedMobileAppItem(String name, String context)
    {
        String text = StringUtils.defaultString(name) + " " + StringUtils.defaultString(context);
        String[] blocked = {"首页", "排行榜", "合集", "专题", "资讯", "攻略", "新闻", "教程", "公告", "快讯", "暂无下载", "暂未上线"};
        for (String word : blocked)
        {
            if (text.contains(word))
            {
                return true;
            }
        }
        return StringUtils.length(cleanHtml(name)) < 2;
    }

    private boolean containsAny(String text, String... keywords)
    {
        String source = StringUtils.defaultString(text);
        for (String keyword : keywords)
        {
            if (StringUtils.isNotBlank(keyword) && source.contains(keyword))
            {
                return true;
            }
        }
        return false;
    }

    private List<Map<String, Object>> dedupeItems(List<Map<String, Object>> items)
    {
        Set<String> seen = new LinkedHashSet<String>();
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> item : items)
        {
            String key = string(item.get("sourceUrl"));
            if (StringUtils.isBlank(key) || seen.contains(key))
            {
                continue;
            }
            seen.add(key);
            result.add(item);
        }
        return result;
    }

    private List<String> extractImages(String html, String sourceUrl, int limit)
    {
        List<String> images = new ArrayList<String>();
        Matcher matcher = IMAGE_PATTERN.matcher(html);
        while (matcher.find() && images.size() < limit)
        {
            String image = absoluteUrl(sourceUrl, matcher.group(1));
            if (StringUtils.isNotBlank(image) && isContentImage(image) && !images.contains(image))
            {
                images.add(image);
            }
        }
        return images;
    }

    private List<String> extractPreferredImages(String html, String sourceUrl, int limit)
    {
        List<String> images = new ArrayList<String>();
        Matcher jsonImages = Pattern.compile("\"images\"\\s*:\\s*\\[([\\s\\S]*?)\\]", Pattern.CASE_INSENSITIVE).matcher(StringUtils.defaultString(html));
        if (jsonImages.find())
        {
            Matcher urlMatcher = Pattern.compile("\"((?:https?:)?//[^\"]+)\"").matcher(jsonImages.group(1));
            while (urlMatcher.find() && images.size() < limit)
            {
                String image = absoluteUrl(sourceUrl, unescapeJson(urlMatcher.group(1)));
                if (StringUtils.isNotBlank(image) && isContentImage(image) && !images.contains(image))
                {
                    images.add(image);
                }
            }
        }
        if (images.size() < limit)
        {
            for (String image : extractGhxiImages(html, sourceUrl, limit))
            {
                if (images.size() >= limit)
                {
                    break;
                }
                if (!images.contains(image))
                {
                    images.add(image);
                }
            }
        }
        if (images.size() < limit)
        {
            String[] preferredBlocks = {
                extractDivByClass(html, "game_img"),
                extractDivByClass(html, "game_img_list"),
                extractDivByClass(html, "imgList"),
                extractDivByClass(html, "screenshot"),
                extractDivByClass(html, "swiper"),
                extractDivByClass(html, "gallery-top"),
                extractDivByClass(html, "hideImg"),
                extractDivByClass(html, "showImg"),
                extractDivByClass(html, "game_pic"),
                extractDivByClass(html, "screenshots"),
                extractDivByClass(html, "detailCont_left2"),
                extractDivByClass(html, "hidden_detail"),
                extractDivById(html, "hiddenDetail"),
                extractDivByClass(html, "cont"),
                sliceHtmlFromMarker(html, "data-lightbox=\"screenshots\"", "</ul>"),
                sliceHtmlFromMarker(html, "class=\"hideImg", "<div class=\"detailCont_right"),
                sliceHtmlFromMarker(html, "\"images\"", "</script>")
            };
            for (String block : preferredBlocks)
            {
                if (StringUtils.isBlank(block))
                {
                    continue;
                }
                for (String image : extractImages(block, sourceUrl, limit))
                {
                    if (images.size() >= limit)
                    {
                        break;
                    }
                    if (!images.contains(image))
                    {
                        images.add(image);
                    }
                }
            }
        }
        if (images.isEmpty())
        {
            for (String image : extractImages(html, sourceUrl, limit * 2))
            {
                if (images.size() >= limit)
                {
                    break;
                }
                if (!images.contains(image))
                {
                    images.add(image);
                }
            }
        }
        return images;
    }

    private List<String> filterScreenshotImages(List<String> images, String iconUrl)
    {
        List<String> result = new ArrayList<String>();
        for (String image : images)
        {
            if (StringUtils.isBlank(image) || !isContentImage(image) || sameImageUrl(image, iconUrl) || result.contains(image))
            {
                continue;
            }
            result.add(image);
        }
        return result;
    }

    private boolean sameImageUrl(String first, String second)
    {
        String a = normalizeImageKey(first);
        String b = normalizeImageKey(second);
        if (StringUtils.isBlank(a) || StringUtils.isBlank(b))
        {
            return false;
        }
        return a.equals(b);
    }

    private String normalizeImageKey(String value)
    {
        String text = StringUtils.trimToEmpty(value).replaceFirst("^https?:", "").toLowerCase(Locale.ROOT);
        int query = text.indexOf('?');
        if (query >= 0)
        {
            text = text.substring(0, query);
        }
        return text.replaceAll("/+$", "");
    }

    private boolean isContentImage(String image)
    {
        String lower = StringUtils.defaultString(image).toLowerCase(Locale.ROOT);
        return !lower.contains("/public/img/logo")
            && !lower.contains("/statics/images/logo")
            && !lower.contains("/wp-content/themes/justnews/")
            && !lower.contains("/wp-content/plugins/vipdown/")
            && !lower.contains("/wp-content/plugins/vip-user-center/")
            && !lower.contains("/wp-content/uploads/2017/10/")
            && !lower.contains("qrcode")
            && !lower.contains("phpqrcode")
            && !lower.contains("wechat")
            && !lower.contains("weixin")
            && !lower.contains("/static/public/game/img/")
            && !lower.contains("hm.baidu")
            && !lower.endsWith(".ico");
    }

    private String firstMatch(String value, Pattern pattern)
    {
        Matcher matcher = pattern.matcher(StringUtils.defaultString(value));
        return matcher.find() ? matcher.group(1) : "";
    }

    private List<String> splitLines(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<String>();
        for (String line : value.split("\\r?\\n"))
        {
            if (StringUtils.isNotBlank(line))
            {
                result.add(line.trim());
            }
        }
        return result;
    }

    private List<String> splitTags(String value)
    {
        List<String> result = new ArrayList<String>();
        for (String tag : StringUtils.defaultString(value).split("[,，/、\\s]+"))
        {
            if (StringUtils.isNotBlank(tag) && !result.contains(tag))
            {
                result.add(tag.trim());
            }
        }
        return result;
    }

    private String scoreText(Object value)
    {
        String text = string(value);
        return StringUtils.isBlank(text) || "0".equals(text) || "0.0".equals(text) ? "0.0" : text;
    }

    private String numberText(Object value, String suffix)
    {
        long number = longValue(value) == null ? 0L : longValue(value).longValue();
        return number + " " + suffix;
    }

    private Long maxLong(Object first, Object second)
    {
        Long a = longValue(first);
        Long b = longValue(second);
        long av = a == null ? 0L : a.longValue();
        long bv = b == null ? 0L : b.longValue();
        return Long.valueOf(Math.max(av, bv));
    }

    private Object[] appendAuditArgs(Object[] args, String createBy, String updateBy)
    {
        Object[] result = new Object[args.length + 2];
        System.arraycopy(args, 0, result, 0, args.length);
        result[args.length] = createBy;
        result[args.length + 1] = updateBy;
        return result;
    }

    private Object[] appendId(Object[] args, String updateBy, Long id)
    {
        Object[] result = new Object[args.length + 2];
        System.arraycopy(args, 0, result, 0, args.length);
        result[args.length] = updateBy;
        result[args.length + 1] = id;
        return result;
    }

    private List<Long> parseIds(String ids)
    {
        List<Long> result = new ArrayList<Long>();
        for (String item : StringUtils.defaultString(ids).split(","))
        {
            Long id = longValue(item);
            if (id != null)
            {
                result.add(id);
            }
        }
        return result;
    }

    private String value(Map<String, ?> map, String key)
    {
        return map == null ? "" : string(map.get(key));
    }

    private String string(Object value)
    {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String firstNonBlank(String first, String second)
    {
        return StringUtils.isNotBlank(first) ? first : second;
    }

    private String firstNonBlank(String first, String second, String... others)
    {
        String result = firstNonBlank(first, second);
        if (StringUtils.isNotBlank(result) || others == null)
        {
            return result;
        }
        for (String item : others)
        {
            if (StringUtils.isNotBlank(item))
            {
                return item;
            }
        }
        return "";
    }

    private String blankToNull(String value)
    {
        return StringUtils.isBlank(value) ? null : value;
    }

    private Long longValue(Object value)
    {
        try
        {
            String text = string(value);
            return StringUtils.isBlank(text) ? null : Long.valueOf(text);
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private Integer intValue(Object value, int fallback)
    {
        try
        {
            String text = string(value);
            return StringUtils.isBlank(text) ? Integer.valueOf(fallback) : Integer.valueOf(text);
        }
        catch (Exception ignored)
        {
            return Integer.valueOf(fallback);
        }
    }

    private String decimalText(Object value)
    {
        String text = string(value);
        return StringUtils.isBlank(text) ? "0" : text;
    }

    private static class SimpleHttpResponse
    {
        private final String body;
        private final Map<String, List<String>> headers;

        private SimpleHttpResponse(String body, Map<String, List<String>> headers)
        {
            this.body = body;
            this.headers = headers == null ? Collections.emptyMap() : headers;
        }

        private String cookieHeader()
        {
            List<String> values = headers.get("Set-Cookie");
            if (values == null)
            {
                values = headers.get("set-cookie");
            }
            if (values == null || values.isEmpty())
            {
                return "";
            }
            List<String> cookies = new ArrayList<String>();
            for (String value : values)
            {
                if (StringUtils.isNotBlank(value))
                {
                    cookies.add(value);
                }
            }
            return StringUtils.join(cookies, ", ");
        }
    }
}
