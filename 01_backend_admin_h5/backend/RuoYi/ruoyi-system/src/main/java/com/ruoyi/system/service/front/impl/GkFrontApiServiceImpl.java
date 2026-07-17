package com.ruoyi.system.service.front.impl;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StreamUtils;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.GkCategory;
import com.ruoyi.system.domain.GkClientVersion;
import com.ruoyi.system.domain.GkGame;
import com.ruoyi.system.domain.GkRankingBoard;
import com.ruoyi.system.domain.GkRankingEntry;
import com.ruoyi.system.domain.GkRemoteBanner;
import com.ruoyi.system.domain.GkRemoteNotice;
import com.ruoyi.system.domain.GkRemoteSplash;
import com.ruoyi.system.domain.GkUserFavorite;
import com.ruoyi.system.domain.GkUserLibrary;
import com.ruoyi.system.domain.GkUserProfile;
import com.ruoyi.system.domain.SysConfig;
import com.ruoyi.system.domain.SysNotice;
import com.ruoyi.system.mapper.GkCategoryMapper;
import com.ruoyi.system.mapper.GkClientVersionMapper;
import com.ruoyi.system.mapper.GkFrontNoticeReadMapper;
import com.ruoyi.system.mapper.GkFrontSearchStatMapper;
import com.ruoyi.system.mapper.GkGameMapper;
import com.ruoyi.system.mapper.GkRankingEntryMapper;
import com.ruoyi.system.mapper.GkUserFavoriteMapper;
import com.ruoyi.system.mapper.GkUserLibraryMapper;
import com.ruoyi.system.mapper.GkUserProfileMapper;
import com.ruoyi.system.mapper.SysNoticeMapper;
import com.ruoyi.system.mapper.SysNoticeReadMapper;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.IGkRemoteBannerService;
import com.ruoyi.system.service.IGkRemoteNoticeService;
import com.ruoyi.system.service.IGkRemoteSplashService;
import com.ruoyi.system.service.IGkRankingBoardService;
import com.ruoyi.system.service.IGkRankingEntryService;
import com.ruoyi.system.service.front.IGkFrontApiService;

@Service
public class GkFrontApiServiceImpl implements IGkFrontApiService
{
    private static final Logger log = LoggerFactory.getLogger(GkFrontApiServiceImpl.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String LEGACY_BOOT_SPLASH_IMAGE = "https://t.alcy.cc/moemp";
    private static final String DEFAULT_BOOT_SPLASH_IMAGE = "https://www.baozangtuku.com/d/file/p/20250715/small957ff69c25e0b51c5fa35a6f32dbcbac.jpg";
    private static final String BAOZANGTUKU_PHONE_SOURCE_URL = "https://www.baozangtuku.com/shouji/";
    private static final String CONFIG_BOOT_SPLASH_IMAGE = "gk.boot.splashImageUrl";
    private static final String CONFIG_BOOT_SPLASH_LINK = "gk.boot.splashTargetUrl";
    private static final String CONFIG_H5_OFFICIAL_QR_TITLE = "gk.h5.footer.officialQrTitle";
    private static final String CONFIG_H5_OFFICIAL_QR_DESC = "gk.h5.footer.officialQrDesc";
    private static final String CONFIG_H5_OFFICIAL_QR_URL = "gk.h5.footer.officialQrUrl";
    private static final String CONFIG_H5_OPERATOR_QR_TITLE = "gk.h5.footer.operatorQrTitle";
    private static final String CONFIG_H5_OPERATOR_QR_DESC = "gk.h5.footer.operatorQrDesc";
    private static final String CONFIG_H5_OPERATOR_QR_URL = "gk.h5.footer.operatorQrUrl";
    private static final String DEFAULT_H5_OFFICIAL_QR_URL = "/img/qr_code.png";
    private static final String TABLE_H5_RANK_MESSAGES = "gk_h5_rank_message";
    private static final String TABLE_FRONT_GAME_STAT = "gk_front_game_stat";
    private static final String TABLE_FRONT_VISIT_STAT = "gk_front_visit_stat";
    private static final String TABLE_FRONT_DAILY_CHECKIN = "gk_front_daily_checkin";
    private static final long WALLPAPER_API_CACHE_TTL_MS = 20L * 60L * 1000L;
    private static final int WALLPAPER_DEFAULT_LIMIT = 30;
    private static final int WALLPAPER_MAX_LIMIT = 60;
    private static final String MT_WALLPAPER_SOURCE_NAME = "\u56fd\u6f2b\u56fe\u5e93";
    private static final String MT_WALLPAPER_SOURCE_URL = "https://m.losi.cc/";
    private static final String MT_WALLPAPER_DEFAULT_PATH = "";
    private static final String GM_WALLPAPER_SOURCE_NAME = "\u7f8e\u56fe";
    private static final String GM_WALLPAPER_API_PATH = "api.php";
    private static final String GM_WALLPAPER_CACHE_PREFIX = "guomantuku:";
    private static final Pattern MT_CATEGORY_PATTERN = Pattern.compile("<a\\s+href=[\"'](?:https?://mt123\\.cc)?/(category|tags)-(\\d+)\\.html[\"'][^>]*(?:title=[\"']([^\"']+)[\"'])?[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern MT_CARD_PATTERN = Pattern.compile("<div\\s+class=[\"']erx-w-item[\"'][\\s\\S]*?<a\\s+href=[\"']([^\"']+)[\"'][^>]*>[\\s\\S]*?<img\\s+src=[\"']([^\"']+)[\"']\\s+alt=[\"']([^\"']*)[\"'][^>]*>[\\s\\S]*?</div>\\s*</div>", Pattern.CASE_INSENSITIVE);
    private static final Pattern MT_JSON_LD_PATTERN = Pattern.compile("<script\\s+type=[\"']application/ld\\+json[\"'][^>]*>([\\s\\S]*?)</script>", Pattern.CASE_INSENSITIVE);
    private static final Pattern MT_DETAIL_JSON_IMAGES_PATTERN = Pattern.compile("\"images\"\\s*:\\s*\\[([\\s\\S]*?)\\]", Pattern.CASE_INSENSITIVE);
    private static final Pattern MT_DETAIL_LIGHTBOX_PATTERN = Pattern.compile("lg-data-src=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE);
    private static final Pattern MT_DETAIL_IMAGE_PATTERN = Pattern.compile("<img\\s+[^>]*src=[\"']([^\"']+/zb_users/upload/[^\"']+)[\"'][^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern MT_RSS_ITEM_PATTERN = Pattern.compile("<item[\\s\\S]*?</item>", Pattern.CASE_INSENSITIVE);
    private static final Pattern MT_RSS_TITLE_PATTERN = Pattern.compile("<title[^>]*>(?:<!\\[CDATA\\[)?([\\s\\S]*?)(?:\\]\\]>)?</title>", Pattern.CASE_INSENSITIVE);
    private static final Pattern MT_RSS_LINK_PATTERN = Pattern.compile("<link[^>]*>(?:<!\\[CDATA\\[)?([\\s\\S]*?)(?:\\]\\]>)?</link>", Pattern.CASE_INSENSITIVE);
    private static final Pattern MT_RSS_DESCRIPTION_PATTERN = Pattern.compile("<description[^>]*>(?:<!\\[CDATA\\[)?([\\s\\S]*?)(?:\\]\\]>)?</description>", Pattern.CASE_INSENSITIVE);
    private static final Pattern JSON_STRING_PATTERN = Pattern.compile("\"([^\"\\\\]*(?:\\\\.[^\"\\\\]*)*)\"");
    private static final Pattern MT_TOTAL_PATTERN = Pattern.compile("共\\s*(\\d+)\\s*套", Pattern.CASE_INSENSITIVE);
    private static final Pattern MT_PAGE_PATTERN = Pattern.compile("href=[\"']([^\"']*(?:category|tags)-\\d+_(\\d+)\\.html)[\"']", Pattern.CASE_INSENSITIVE);
    private static final Pattern MT_SEARCH_PAGE_PATTERN = Pattern.compile("href=[\"'][^\"']*search\\.php\\?[^\"']*(?:&amp;|&)page=(\\d+)[^\"']*[\"']", Pattern.CASE_INSENSITIVE);
    private static final Pattern LOSI_IMAGE_ITEM_PATTERN = Pattern.compile("<div\\s+class=[\"']image-item[\"'][\\s\\S]*?data-img-info='([^']+)'[\\s\\S]*?<img\\s+[^>]*data-src=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE);
    private static final long PUBLIC_API_CACHE_TTL_MS = 2L * 60L * 1000L;
    private static final long LOOKUP_CACHE_TTL_MS = 5L * 60L * 1000L;
    private static final int HOME_RECOMMENDATION_LIMIT = 160;
    private static final int HOME_LATEST_LIMIT = 500;
    private static final List<String> H5_CANONICAL_CATEGORIES = Collections.unmodifiableList(Arrays.asList(
        "Galgame",
        "\u52a8\u4f5c\u5192\u9669",
        "\u7b56\u7565\u6218\u7565",
        "\u56fd\u98ce\u4ed9\u4fa0",
        "\u8089\u9e3d\u6e38\u620f",
        "\u7ade\u901f\u4f53\u80b2",
        "\u76ca\u667a\u4f11\u95f2",
        "\u6a21\u62df\u7ecf\u8425",
        "\u89d2\u8272\u626e\u6f14",
        "\u683c\u6597\u5bf9\u6218",
        "\u67aa\u6218\u5c04\u51fb",
        "\u6050\u6016\u60ca\u609a",
        "\u590d\u53e4\u7ecf\u5178",
        "\u56de\u5408\u6218\u68cb"
    ));

    private static final SimpleDateFormat DATE_TIME_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd");
    private static final DecimalFormat SCORE_FORMAT = new DecimalFormat("0.0");

    private final ConcurrentMap<String, TimedValue<Map<String, Object>>> publicApiCache = new ConcurrentHashMap<String, TimedValue<Map<String, Object>>>();
    private final ConcurrentMap<String, TimedValue<Map<String, Object>>> wallpaperApiCache = new ConcurrentHashMap<String, TimedValue<Map<String, Object>>>();
    private volatile TimedValue<List<GkGame>> publishedGamesCache;
    private volatile TimedValue<Map<Long, List<GkGame>>> gamesByCategoryCache;
    private volatile TimedValue<Map<Long, List<Long>>> categoryIdsByGameCache;
    private volatile TimedValue<List<GkCategory>> homeCategoriesCache;
    private volatile TimedValue<List<GkCategory>> searchCategoriesCache;
    private volatile TimedValue<List<GkCategory>> activeCategoriesCache;

    @Autowired
    private GkGameMapper gkGameMapper;

    @Autowired
    private GkCategoryMapper gkCategoryMapper;

    @Autowired
    private IGkRankingBoardService gkRankingBoardService;

    @Autowired
    private IGkRankingEntryService gkRankingEntryService;

    @Autowired
    private GkRankingEntryMapper gkRankingEntryMapper;

    @Autowired
    private GkUserFavoriteMapper gkUserFavoriteMapper;

    @Autowired
    private GkUserLibraryMapper gkUserLibraryMapper;

    @Autowired
    private GkUserProfileMapper gkUserProfileMapper;

    @Autowired
    private SysNoticeMapper sysNoticeMapper;

    @Autowired
    private GkFrontNoticeReadMapper gkFrontNoticeReadMapper;

    @Autowired
    private GkFrontSearchStatMapper gkFrontSearchStatMapper;

    @Autowired
    private GkClientVersionMapper gkClientVersionMapper;

    @Autowired
    private ISysConfigService sysConfigService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private IGkRemoteSplashService remoteSplashService;

    @Autowired
    private IGkRemoteNoticeService remoteNoticeService;

    @Autowired
    private IGkRemoteBannerService remoteBannerService;

    private static final class TimedValue<T>
    {
        private final T value;
        private final long createdAt;

        private TimedValue(T value)
        {
            this.value = value;
            this.createdAt = System.currentTimeMillis();
        }

        private boolean isFresh(long ttlMillis)
        {
            return value != null && (System.currentTimeMillis() - createdAt) < ttlMillis;
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    public void warmFrontCaches()
    {
        tryWarmCache(new Runnable()
        {
            @Override
            public void run()
            {
                ensureFrontGameStatTable();
            }
        }, "frontGameStatTable");
        tryWarmCache(new Runnable()
        {
            @Override
            public void run()
            {
                ensureFrontDailyCheckinTable();
            }
        }, "frontDailyCheckinTable");
        tryWarmCache(new Runnable()
        {
            @Override
            public void run()
            {
                syncH5CanonicalCategories();
                enforceTouchGalGalgameCategory(queryCategoryIdByName("Galgame"));
            }
        }, "h5CanonicalCategories");
        tryWarmCache(new Runnable()
        {
            @Override
            public void run()
            {
                refreshPublishedGamesCache();
            }
        }, "publishedGames");
        tryWarmCache(new Runnable()
        {
            @Override
            public void run()
            {
                refreshGamesByCategoryCache();
            }
        }, "gamesByCategory");
        tryWarmCache(new Runnable()
        {
            @Override
            public void run()
            {
                refreshCategoryCaches();
            }
        }, "categories");
        tryWarmCache(new Runnable()
        {
            @Override
            public void run()
            {
                buildHomeFeed(null);
            }
        }, "homeFeed");
        tryWarmCache(new Runnable()
        {
            @Override
            public void run()
            {
                buildRankOverview();
            }
        }, "rankOverview");
        tryWarmCache(new Runnable()
        {
            @Override
            public void run()
            {
                buildSearchDiscovery();
            }
        }, "searchDiscovery");
        tryWarmCache(new Runnable()
        {
            @Override
            public void run()
            {
                buildFooterQrConfig();
            }
        }, "footerQr");
        tryWarmCache(new Runnable()
        {
            @Override
            public void run()
            {
                buildWallpaperDiscovery();
            }
        }, "wallpaperDiscovery");
        tryWarmCache(new Runnable()
        {
            @Override
            public void run()
            {
                enforceTouchGalGalgameCategory(queryCategoryIdByName("Galgame"));
                invalidateFrontLookupCaches();
                invalidatePublicApiCaches("homeFeed", "rankOverview", "searchDiscovery");
            }
        }, "touchGalGalgameGuard");
    }

    private void tryWarmCache(Runnable task, String name)
    {
        try
        {
            task.run();
        }
        catch (Exception ex)
        {
            log.warn("H5 front cache warmup skipped: {}", name, ex);
        }
    }

    @Override
    public Map<String, Object> buildHomeFeed(Long userId)
    {
        if (userId != null)
        {
            return buildHomeFeedPayload(userId);
        }
        return getCachedPublicPayload("homeFeed", new Supplier<Map<String, Object>>()
        {
            @Override
            public Map<String, Object> get()
            {
                return buildHomeFeedPayload(null);
            }
        });
    }

    @Override
    public Map<String, Object> buildHomeSiteStats()
    {
        return getCachedPublicPayload("homeSiteStats", new Supplier<Map<String, Object>>()
        {
            @Override
            public Map<String, Object> get()
            {
                return buildHomeSiteStatsPayload();
            }
        });
    }

    private Map<String, Object> buildHomeFeedPayload(Long userId)
    {
        List<GkGame> games = getPublishedGames();
        List<GkGame> recommended = games.stream().filter(this::isRecommended).collect(Collectors.toList());
        List<GkGame> newest = new ArrayList<GkGame>(games);
        newest.sort(this::compareNewestGames);

        List<GkCategory> homeCategories = getHomeCategories();
        List<GkGame> mixedCategoryGames = buildMixedCategoryGames(homeCategories, 18, 140);
        Map<Long, Long> popularityMetrics = loadPopularityMetricCounts();
        List<GkGame> hotGames = selectTopGamesByMetric(games, 36, "hot_list", popularityMetrics);

        List<Map<String, Object>> heroSlides = buildRemoteHeroSlides();
        if (heroSlides.isEmpty())
        {
            heroSlides = recommended.isEmpty()
                ? newest.stream().limit(4).map(this::toHeroSlide).collect(Collectors.toList())
                : recommended.stream().limit(4).map(this::toHeroSlide).collect(Collectors.toList());
        }
        if (heroSlides.size() < 3)
        {
            appendFallbackHeroSlides(heroSlides, recommended.isEmpty() ? newest : recommended, 3);
            appendFallbackHeroSlides(heroSlides, newest, 3);
        }

        List<Map<String, Object>> popularRanks = new ArrayList<Map<String, Object>>();
        List<Map<String, Object>> popularRankGroups = new ArrayList<Map<String, Object>>();
        Map<String, List<GkGame>> smartCategoryGames = buildSmartCategoryGames(games);
        for (Map.Entry<String, List<GkGame>> entry : smartCategoryGames.entrySet())
        {
            List<GkGame> categoryRanks = entry.getValue().stream().limit(10).collect(Collectors.toList());
            List<Map<String, Object>> groupItems = new ArrayList<Map<String, Object>>();
            for (int index = 0; index < categoryRanks.size(); index++)
            {
                Map<String, Object> rankItem = toPopularRank(categoryRanks.get(index), index + 1, entry.getKey());
                groupItems.add(rankItem);
            }
            if (!groupItems.isEmpty())
            {
                Map<String, Object> group = new LinkedHashMap<String, Object>();
                group.put("category", entry.getKey());
                group.put("items", groupItems);
                popularRankGroups.add(group);
            }
        }
        List<GkGame> hotSource = hotGames.isEmpty() ? newest : hotGames;
        for (int index = 0; index < Math.min(18, hotSource.size()); index++)
        {
            GkGame game = hotSource.get(index);
            popularRanks.add(toPopularRank(game, index + 1, resolveSmartCategory(game)));
        }
        if (popularRanks.isEmpty())
        {
            for (int index = 0; index < Math.min(6, newest.size()); index++)
            {
                GkGame game = newest.get(index);
                popularRanks.add(toPopularRank(game, index + 1, resolveSmartCategory(game)));
            }
        }

        GkGame featured = !recommended.isEmpty() ? recommended.get(0) : (!mixedCategoryGames.isEmpty() ? mixedCategoryGames.get(0) : (newest.isEmpty() ? null : newest.get(0)));
        List<GkGame> recommendationSource = !hotGames.isEmpty() ? hotGames : (!mixedCategoryGames.isEmpty() ? mixedCategoryGames : (!recommended.isEmpty() ? recommended : newest));
        List<Map<String, Object>> recommendationList = recommendationSource.stream().limit(HOME_RECOMMENDATION_LIMIT)
            .map(game -> toRecommendationCard(game, resolveSmartCategory(game), resolveSmartSecondaryCategory(game)))
            .collect(Collectors.toList());
        List<Map<String, Object>> latestReleases = newest.stream().limit(HOME_LATEST_LIMIT)
            .map(game -> toRecommendationCard(game, resolveSmartCategory(game), resolveSmartSecondaryCategory(game)))
            .collect(Collectors.toList());
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("hero_slides", heroSlides);
        result.put("popular_ranks", popularRanks);
        result.put("popular_rank_groups", popularRankGroups);
        result.put("featured_game", featured == null ? null : toFeaturedGame(featured, resolveSmartCategory(featured)));
        result.put("recommendation_list", recommendationList);
        result.put("latest_releases", latestReleases);
        result.put("home_stats", buildHomeTopStatsPayload(games));
        result.put("site_stats", buildHomeSiteStatsPayload());
        result.put("friend_links", buildFooterFriendLinks());
        return result;
    }

    private List<Map<String, Object>> buildFooterFriendLinks()
    {
        List<Map<String, Object>> links = new ArrayList<Map<String, Object>>();
        try
        {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select link_name, link_url, remark from gk_friend_link where status = '0' and coalesce(link_url, '') <> '' order by sort_order asc, link_id desc");
            for (Map<String, Object> row : rows)
            {
                String title = StringUtils.trimToEmpty(String.valueOf(row.get("link_name")));
                String url = StringUtils.trimToEmpty(String.valueOf(row.get("link_url")));
                if (StringUtils.isBlank(title) || StringUtils.isBlank(url))
                {
                    continue;
                }
                Map<String, Object> item = new LinkedHashMap<String, Object>();
                item.put("title", title);
                item.put("url", url);
                item.put("note", StringUtils.defaultIfBlank(StringUtils.trimToEmpty(String.valueOf(row.get("remark"))), "\u5408\u4f5c\u7ad9\u70b9"));
                links.add(item);
                if (links.size() >= 8)
                {
                    break;
                }
            }
        }
        catch (Exception ex)
        {
            log.debug("Build footer friend links failed", ex);
        }
        if (links.isEmpty())
        {
            appendSourceSiteFriendLinks(links);
        }
        return links;
    }

    private void appendSourceSiteFriendLinks(List<Map<String, Object>> links)
    {
        try
        {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select site_name, base_url, remark from gk_source_site where status = '0' and coalesce(base_url, '') <> '' order by source_site_id asc");
            for (Map<String, Object> row : rows)
            {
                String title = StringUtils.trimToEmpty(String.valueOf(row.get("site_name")));
                String url = StringUtils.trimToEmpty(String.valueOf(row.get("base_url")));
                if (StringUtils.isBlank(title) || StringUtils.isBlank(url))
                {
                    continue;
                }
                Map<String, Object> item = new LinkedHashMap<String, Object>();
                item.put("title", title);
                item.put("url", url);
                item.put("note", StringUtils.defaultIfBlank(StringUtils.trimToEmpty(String.valueOf(row.get("remark"))), "\u5408\u4f5c\u7ad9\u70b9"));
                links.add(item);
                if (links.size() >= 8)
                {
                    break;
                }
            }
        }
        catch (Exception ex)
        {
            log.debug("Build fallback source links failed", ex);
        }
    }

    private void appendFallbackHeroSlides(List<Map<String, Object>> heroSlides, List<GkGame> games, int limit)
    {
        if (heroSlides == null || games == null || games.isEmpty())
        {
            return;
        }
        Set<String> seen = new LinkedHashSet<String>();
        for (Map<String, Object> slide : heroSlides)
        {
            Object gameId = slide.get("game_id");
            Object title = slide.get("title");
            if (gameId != null)
            {
                seen.add("game:" + String.valueOf(gameId));
            }
            if (title != null)
            {
                seen.add("title:" + String.valueOf(title));
            }
        }
        for (GkGame game : games)
        {
            if (game == null || game.getGameId() == null)
            {
                continue;
            }
            String gameKey = "game:" + String.valueOf(game.getGameId());
            String titleKey = "title:" + StringUtils.defaultString(game.getGameName());
            if (seen.contains(gameKey) || seen.contains(titleKey))
            {
                continue;
            }
            heroSlides.add(toHeroSlide(game));
            seen.add(gameKey);
            seen.add(titleKey);
            if (heroSlides.size() >= limit)
            {
                return;
            }
        }
    }

    @Override
    public Map<String, Object> buildRankOverview()
    {
        return getCachedPublicPayload("rankOverview", new Supplier<Map<String, Object>>()
        {
            @Override
            public Map<String, Object> get()
            {
                return buildRankOverviewPayload();
            }
        });
    }

    private Map<String, Object> buildRankOverviewPayload()
    {
        syncAlgorithmRankingEntriesQuietly();
        List<GkRankingBoard> boards = getActiveBoards();
        List<Map<String, Object>> overviewPayloads = buildOverviewBoardPayloads(boards);
        if (overviewPayloads.isEmpty())
        {
            List<GkGame> fallbackGames = buildMixedCategoryGames(getRankCategories(), 5, 24);
            if (!fallbackGames.isEmpty())
            {
                List<Map<String, Object>> podium = new ArrayList<Map<String, Object>>();
                List<Map<String, Object>> rankList = new ArrayList<Map<String, Object>>();
                for (int i = 0; i < Math.min(3, fallbackGames.size()); i++)
                {
                    podium.add(toPodiumDisplayCard(fallbackGames.get(i), i + 1));
                }
                for (int i = 0; i < fallbackGames.size(); i++)
                {
                    rankList.add(toRankListDisplayCard(fallbackGames.get(i), i + 1));
                }
                Map<String, Object> fallbackPayload = new LinkedHashMap<String, Object>();
                fallbackPayload.put("name", "\u70ed\u5ea6\u4e0a\u5347");
                fallbackPayload.put("board_type", "heat_rising");
                fallbackPayload.put("podium_cards", podium);
                fallbackPayload.put("rank_list", rankList);
                fallbackPayload.put("upcoming_cards", buildFallbackUpcomingCards(4));
                overviewPayloads.add(fallbackPayload);
            }
        }
        if (!overviewPayloads.isEmpty())
        {
            List<String> tabs = overviewPayloads.stream().map(item -> String.valueOf(item.get("name"))).collect(Collectors.toList());
            Map<String, Object> activePayload = overviewPayloads.get(0);

            Map<String, Object> result = new LinkedHashMap<String, Object>();
            result.put("tabs", tabs);
            result.put("board_payloads", overviewPayloads);
            result.put("podium_cards", activePayload.get("podium_cards"));
            result.put("rank_list", activePayload.get("rank_list"));
            result.put("sustained_rank_list", buildSustainedHeatRankList());
            result.put("upcoming_cards", activePayload.get("upcoming_cards"));
            result.put("message_board", buildRankMessageBoard());
            return result;
        }
        List<Map<String, Object>> boardPayloads = new ArrayList<Map<String, Object>>();
        for (GkRankingBoard board : boards)
        {
            List<GkGame> boardGames = selectBalancedOverallBoardGames(board.getBoardType(), 12, 2);
            if (boardGames.isEmpty())
            {
                boardGames = buildMixedCategoryGames(getHomeCategories(), 3, 12);
            }
            if (boardGames.isEmpty())
            {
                continue;
            }

            List<GkGame> podiumSource = selectDiverseGames(boardGames, 3, 1);
            if (podiumSource.size() < 3)
            {
                podiumSource = boardGames.stream().limit(3).collect(Collectors.toList());
            }
            List<Map<String, Object>> podium = new ArrayList<Map<String, Object>>();
            for (int i = 0; i < Math.min(3, podiumSource.size()); i++)
            {
                podium.add(toPodiumDisplayCard(podiumSource.get(i), i + 1));
            }

            List<Map<String, Object>> rankList = new ArrayList<Map<String, Object>>();
            for (int i = 0; i < boardGames.size(); i++)
            {
                rankList.add(toRankListDisplayCard(boardGames.get(i), i + 1));
            }

            List<Map<String, Object>> upcoming = getUpcomingPreviewCards(board, 4);
            if (upcoming.isEmpty())
            {
                upcoming = buildFallbackUpcomingCards(4);
            }

            Map<String, Object> boardPayload = new LinkedHashMap<String, Object>();
            boardPayload.put("name", board.getBoardName());
            boardPayload.put("board_type", board.getBoardType());
            boardPayload.put("podium_cards", podium);
            boardPayload.put("rank_list", rankList);
            boardPayload.put("upcoming_cards", upcoming);
            boardPayloads.add(boardPayload);
        }

        if (boardPayloads.isEmpty())
        {
            List<GkGame> fallbackGames = buildMixedCategoryGames(getHomeCategories(), 3, 12);
            List<Map<String, Object>> podium = new ArrayList<Map<String, Object>>();
            for (int i = 0; i < Math.min(3, fallbackGames.size()); i++)
            {
                podium.add(toPodiumDisplayCard(fallbackGames.get(i), i + 1));
            }
            List<Map<String, Object>> rankList = new ArrayList<Map<String, Object>>();
            for (int i = 0; i < fallbackGames.size(); i++)
            {
                rankList.add(toRankListDisplayCard(fallbackGames.get(i), i + 1));
            }
            Map<String, Object> fallbackPayload = new LinkedHashMap<String, Object>();
            fallbackPayload.put("name", "闂備胶绮崺鍫ュ矗閸愩剮娑㈩敆閳ь剟锝炲Δ鈧…銊╁礃閵娧屾Ч");
            fallbackPayload.put("board_type", "hot_list");
            fallbackPayload.put("podium_cards", podium);
            fallbackPayload.put("rank_list", rankList);
            fallbackPayload.put("upcoming_cards", buildFallbackUpcomingCards(4));
            boardPayloads.add(fallbackPayload);
        }

        List<String> tabs = boardPayloads.stream().map(item -> String.valueOf(item.get("name"))).collect(Collectors.toList());
        Map<String, Object> activePayload = boardPayloads.get(0);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("tabs", tabs);
        result.put("board_payloads", boardPayloads);
        result.put("podium_cards", activePayload.get("podium_cards"));
        result.put("rank_list", activePayload.get("rank_list"));
        result.put("sustained_rank_list", buildSustainedHeatRankList());
        result.put("upcoming_cards", activePayload.get("upcoming_cards"));
        result.put("message_board", buildRankMessageBoard());
        return result;
    }

    @Override
    public Map<String, Object> buildHotRankScenes()
    {
        List<GkCategory> hotCategories = getTopCategoriesForHotScenes(4);
        List<Map<String, Object>> scenes = new ArrayList<Map<String, Object>>();
        for (GkCategory category : hotCategories)
        {
            List<GkGame> games = selectTopGamesByCategory(category.getCategoryId(), 21, "hot_list");
            if (games.isEmpty())
            {
                continue;
            }

            Map<String, Object> scene = new LinkedHashMap<String, Object>();
            scene.put("id", category.getCategoryId());
            scene.put("name", category.getCategoryName());
            scene.put("hero", toHotHero(games.get(0), category.getCategoryName()));
            List<Map<String, Object>> listCards = new ArrayList<Map<String, Object>>();
            for (int i = 1; i < games.size(); i++)
            {
                listCards.add(toHotListCard(games.get(i), i + 1));
            }
            scene.put("listCards", listCards);
            scenes.add(scene);
        }

        List<String> chips = scenes.stream().map(item -> String.valueOf(item.get("name"))).collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("chips", chips);
        result.put("scenes", scenes);
        return result;
    }

    @Override
    public Map<String, Object> buildSearchDiscovery()
    {
        return getCachedPublicPayload("searchDiscovery", new Supplier<Map<String, Object>>()
        {
            @Override
            public Map<String, Object> get()
            {
                return buildSearchDiscoveryPayload();
            }
        });
    }

    private Map<String, Object> buildSearchDiscoveryPayload()
    {
        List<GkGame> games = getPublishedGames();
        List<GkCategory> categories = getSearchCategories();
        List<GkGame> trendingGames = buildTrendingGameList(games, categories, 8);
        if (trendingGames.isEmpty())
        {
            trendingGames = games.stream().limit(8).collect(Collectors.toList());
        }

        List<Map<String, Object>> trendingList = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < trendingGames.size(); i++)
        {
            GkGame game = trendingGames.get(i);
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", game.getGameId());
            item.put("rank", i + 1);
            item.put("title", game.getGameName());
            item.put("heat", buildSearchHeatText(game, i));
            item.put("tone", i == 0 ? "hot" : (i == 1 ? "gold" : "cool"));
            item.put("flag", isRecentGame(game, 2) ? "new" : (i <= 1 ? "up" : ""));
            item.put("image", pickGameImage(game));
            item.put("genre", StringUtils.defaultIfBlank(game.getGameTypeText(), buildCategoryLabel(game)));
            trendingList.add(item);
        }

        String fallbackCategoryImage = games.isEmpty() ? "" : pickGameImage(games.get(0));
        List<Map<String, Object>> categoryCards = categories.stream().map(this::toResolvedCategoryCard).peek(item -> {
            if (StringUtils.isBlank(String.valueOf(item.get("image"))))
            {
                item.put("image", fallbackCategoryImage);
            }
        }).collect(Collectors.toList());
        List<Map<String, Object>> categorySections = buildDiscoverCategorySections(categories);
        List<Map<String, Object>> discoverList = buildNewestDiscoverGames(categories, 120).stream().map(this::toDiscoverCard).collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("trending_list", trendingList);
        result.put("category_cards", categoryCards);
        result.put("category_sections", categorySections);
        result.put("discover_list", discoverList);
        result.put("total_count", Integer.valueOf(games.size()));
        return result;
    }

    @Override
    public Map<String, Object> buildSearchResults(String keyword)
    {
        String normalized = StringUtils.trimToEmpty(keyword).toLowerCase(Locale.ROOT);
        List<GkGame> matched = getPublishedGames().stream()
            .filter(game -> matchesKeyword(game, normalized))
            .collect(Collectors.toList());
        if (StringUtils.isNotBlank(normalized) && !matched.isEmpty())
        {
            GkGame bestMatch = selectBestSearchStatTarget(matched, normalized);
            if (bestMatch != null)
            {
                recordSearchHit(keyword, bestMatch);
            }
        }

        List<Map<String, Object>> results = matched.stream().map(this::toSearchResultCard).collect(Collectors.toList());
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("keyword", StringUtils.defaultString(keyword));
        payload.put("results", results);
        return payload;
    }

    @Override
    public Map<String, Object> buildGameDetail(Long gameId, Long userId)
    {
        GkGame game = gkGameMapper.selectGameById(gameId);
        if (game == null || !isPublished(game))
        {
            throw new ServiceException("Game not found.");
        }
        recordGameView(gameId);

        boolean favorited = userId != null && gkUserFavoriteMapper.countByUserIdAndGameId(userId, gameId) > 0;
        GkUserLibrary library = userId == null ? null : gkUserLibraryMapper.selectByUserIdAndGameId(userId, gameId);
        Map<String, Object> stat = buildGameStatPayload(gameId);

        Map<String, Object> detail = new LinkedHashMap<String, Object>();
        detail.put("id", game.getGameId());
        detail.put("title", game.getGameName());
        String categoryLabel = buildCategoryLabel(game);
        detail.put("genre", categoryLabel);
        detail.put("category", categoryLabel);
        detail.put("size", StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "未知大小"));
        detail.put("rating", formatScore(game));
        detail.put("rating_count", buildRatingCount(game));
        detail.put("cover_url", pickGameImage(game));
        detail.put("icon_url", pickGameIcon(game));
        detail.put("screenshots", splitScreenshots(game.getScreenshotUrlsText()));
        detail.put("summary", StringUtils.defaultIfBlank(game.getDescription(), game.getSummary()));
        detail.put("tags", buildTags(game));
        detail.put("is_favorited", favorited);
        detail.put("library_status", library == null ? "not_added" : StringUtils.defaultIfBlank(library.getLibraryStatus(), "normal"));
        detail.put("primary_action", buildPrimaryAction(library));
        detail.put("version", StringUtils.defaultIfBlank(game.getInitialVersionName(), "1.0"));
        detail.put("updated_at", formatDateTime(game.getUpdateTime(), game.getCreateTime()));
        detail.put("download_url", game.getPrimaryDownloadUrl());
        detail.put("download_provider", game.getPrimaryDownloadProvider());
        detail.put("extract_code", game.getPrimaryExtractCode());
        detail.put("developer", StringUtils.defaultIfBlank(game.getDeveloperName(), ""));
        detail.put("publisher", StringUtils.defaultIfBlank(game.getPublisherName(), ""));
        detail.put("platform", StringUtils.defaultIfBlank(game.getPlatformText(), "Windows"));
        detail.put("language", StringUtils.defaultIfBlank(game.getLanguageText(), ""));
        detail.put("publish_year", StringUtils.defaultIfBlank(game.getPublishYear(), ""));
        detail.put("view_count", stat.get("view_count"));
        detail.put("transfer_count", stat.get("transfer_count"));
        detail.put("trend_percent", stat.get("trend_percent"));
        detail.put("system_requirements", buildSystemRequirementsPayload(game));

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("game", detail);
        return result;
    }

    @Override
    public Map<String, Object> recordGameTransfer(Long gameId)
    {
        GkGame game = gkGameMapper.selectGameById(gameId);
        if (game == null || !isPublished(game))
        {
            throw new ServiceException("Game not found.");
        }
        incrementGameStat(gameId, "transfer_count", "last_transfer_at");

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("success", true);
        result.put("game_id", gameId);
        return result;
    }

    @Override
    public Map<String, Object> buildDailyCheckin(Long userId)
    {
        return buildDailyCheckinPayload(userId, false);
    }

    @Override
    @Transactional
    public Map<String, Object> performDailyCheckin(Long userId)
    {
        return buildDailyCheckinPayload(userId, true);
    }

    @Override
    public Map<String, Object> recordVisit(Map<String, Object> payload, String ipaddr, String userAgent)
    {
        try
        {
            ensureFrontVisitStatTable();
            String visitorId = StringUtils.substring(StringUtils.defaultIfBlank(
                readString(payload, "visitor_id", ""), buildVisitorId(ipaddr, userAgent)), 0, 64);
            String pageKey = StringUtils.substring(readString(payload, "page", "home"), 0, 64);
            String routePath = StringUtils.substring(readString(payload, "route", ""), 0, 255);
            String referrer = StringUtils.substring(readString(payload, "referrer", ""), 0, 500);
            Integer screenWidth = clampInteger(toInteger(payload == null ? null : payload.get("screen_width")), 0, 10000);
            Integer screenHeight = clampInteger(toInteger(payload == null ? null : payload.get("screen_height")), 0, 10000);

            jdbcTemplate.update("insert into " + TABLE_FRONT_VISIT_STAT
                + " (visitor_id, page_key, route_path, referrer, screen_width, screen_height, ipaddr, user_agent, create_time)"
                + " values (?, ?, ?, ?, ?, ?, ?, ?, now())",
                visitorId,
                StringUtils.defaultIfBlank(pageKey, "home"),
                routePath,
                referrer,
                screenWidth,
                screenHeight,
                StringUtils.substring(StringUtils.trimToEmpty(ipaddr), 0, 64),
                StringUtils.substring(StringUtils.trimToEmpty(userAgent), 0, 255));
            invalidatePublicApiCaches("homeFeed", "homeSiteStats");
        }
        catch (Exception ex)
        {
            log.debug("Record front visit failed", ex);
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("success", true);
        return result;
    }

    @Override
    public Map<String, Object> buildPlayerOverview(Long userId)
    {
        GkUserProfile profile = getOrCreateProfile(userId);
        refreshProfileStats(profile);

        List<GkUserLibrary> libraries = gkUserLibraryMapper.selectByUserId(userId);
        List<Map<String, Object>> downloadQueue = libraries.stream()
            .filter(item -> !"installed".equalsIgnoreCase(item.getLibraryStatus()))
            .limit(3)
            .map(item -> {
                GkGame game = gkGameMapper.selectGameById(item.getGameId());
                Map<String, Object> row = new LinkedHashMap<String, Object>();
                row.put("title", game == null ? "未知游戏" : game.getGameName());
                row.put("progress", estimateProgress(item.getLibraryStatus()));
                return row;
            })
            .collect(Collectors.toList());

        Map<String, Object> stats = new LinkedHashMap<String, Object>();
        stats.put("unread_notifications", countUnreadNotifications(userId));
        stats.put("library_count", profile.getLibraryCount() == null ? 0 : profile.getLibraryCount());
        stats.put("favorites_count", profile.getFavoritesCount() == null ? 0 : profile.getFavoritesCount());

        Map<String, Object> summary = new LinkedHashMap<String, Object>();
        int libraryCount = profile.getLibraryCount() == null ? 0 : profile.getLibraryCount();
        int favoriteCount = profile.getFavoritesCount() == null ? 0 : profile.getFavoritesCount();
        summary.put("weekly_play_minutes", libraryCount * 18);
        summary.put("achievement_points", libraryCount * 10 + favoriteCount * 5);
        summary.put("badge_level", buildBadgeLevel(libraryCount, favoriteCount));
        summary.put("installed_game_count", libraries.stream().filter(item -> "installed".equalsIgnoreCase(item.getLibraryStatus())).count());

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("download_queue", downloadQueue);
        result.put("stats", stats);
        result.put("profile_summary", summary);
        return result;
    }

    @Override
    public Map<String, Object> buildPlayerLibrary(Long userId)
    {
        List<Map<String, Object>> items = gkUserLibraryMapper.selectByUserId(userId).stream()
            .map(this::toLibraryItem)
            .filter(item -> item != null)
            .collect(Collectors.toList());
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("items", items);
        return result;
    }

    @Override
    public Map<String, Object> buildPlayerFavorites(Long userId)
    {
        List<Map<String, Object>> items = gkUserFavoriteMapper.selectByUserId(userId).stream()
            .map(this::toFavoriteItem)
            .filter(item -> item != null)
            .collect(Collectors.toList());
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("items", items);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> toggleFavorite(Long userId, Long gameId)
    {
        boolean active = gkUserFavoriteMapper.countByUserIdAndGameId(userId, gameId) == 0;
        if (active)
        {
            gkUserFavoriteMapper.insertFavorite(userId, gameId);
        }
        else
        {
            gkUserFavoriteMapper.deleteFavorite(userId, gameId);
        }
        refreshProfileStats(getOrCreateProfile(userId));
        incrementGameStat(gameId, "transfer_count", "last_transfer_at");

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("active", active);
        result.put("detail", active ? "已加入收藏" : "已取消收藏");
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> queueLibraryGame(Long userId, Long gameId)
    {
        GkUserLibrary library = gkUserLibraryMapper.selectByUserIdAndGameId(userId, gameId);
        if (library == null)
        {
            library = new GkUserLibrary();
            library.setUserId(userId);
            library.setGameId(gameId);
            library.setVersionId(currentVersionId(gameId));
            library.setLibraryStatus("queued");
            library.setLastDownloadAt(new Date());
            gkUserLibraryMapper.insertLibrary(library);
        }
        else
        {
            library.setVersionId(currentVersionId(gameId));
            library.setLibraryStatus("queued");
            library.setLastDownloadAt(new Date());
            gkUserLibraryMapper.updateLibrary(library);
        }
        refreshProfileStats(getOrCreateProfile(userId));

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("status", "queued");
        result.put("detail", "已加入下载队列");
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> advanceLibraryGame(Long userId, Long gameId)
    {
        GkUserLibrary library = gkUserLibraryMapper.selectByUserIdAndGameId(userId, gameId);
        if (library == null)
        {
            queueLibraryGame(userId, gameId);
            library = gkUserLibraryMapper.selectByUserIdAndGameId(userId, gameId);
        }

        String nextStatus;
        if ("queued".equalsIgnoreCase(library.getLibraryStatus()) || "pending".equalsIgnoreCase(library.getLibraryStatus()))
        {
            nextStatus = "downloading";
        }
        else if ("downloading".equalsIgnoreCase(library.getLibraryStatus()))
        {
            nextStatus = "installed";
        }
        else
        {
            nextStatus = "installed";
        }
        library.setLibraryStatus(nextStatus);
        library.setVersionId(currentVersionId(gameId));
        library.setLastDownloadAt(new Date());
        gkUserLibraryMapper.updateLibrary(library);
        refreshProfileStats(getOrCreateProfile(userId));

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("status", nextStatus);
        result.put("detail", "游戏库状态已更新");
        return result;
    }

    @Override
    public Map<String, Object> buildPlayerNotifications(Long userId)
    {
        SysNotice query = new SysNotice();
        List<SysNotice> notices = sysNoticeMapper.selectNoticeList(query);
        Set<Long> readIds = new HashSet<Long>(gkFrontNoticeReadMapper.selectReadNoticeIdsByUserId(userId));
        List<Map<String, Object>> items = notices.stream()
            .filter(notice -> "0".equals(notice.getStatus()))
            .limit(20)
            .map(notice -> {
                Map<String, Object> item = new LinkedHashMap<String, Object>();
                item.put("id", notice.getNoticeId());
                item.put("title", notice.getNoticeTitle());
                item.put("content", StringUtils.defaultString(notice.getNoticeContent()));
                item.put("is_read", readIds.contains(notice.getNoticeId()));
                item.put("action_url", "/pages/settings/notifications");
                item.put("related_game_id", null);
                item.put("type", "1".equals(notice.getNoticeType()) ? "notice" : "announcement");
                return item;
            })
            .collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("items", items);
        return result;
    }

    @Override
    public Map<String, Object> buildNotificationSettings(Long userId)
    {
        GkUserProfile profile = getOrCreateProfile(userId);
        Map<String, Object> settings = buildDefaultNotificationSettings();
        settings.putAll(parsePreferenceJson(profile.getNoticePrefJson()));

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("settings", settings);
        result.put("updated_at", formatDateTime(profile.getUpdateTime(), profile.getCreateTime()));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> updateNotificationSettings(Long userId, Map<String, Object> payload)
    {
        GkUserProfile profile = getOrCreateProfile(userId);
        Map<String, Object> settings = buildDefaultNotificationSettings();
        settings.putAll(parsePreferenceJson(profile.getNoticePrefJson()));

        settings.put("global_enabled", readBoolean(payload, "global_enabled", readBoolean(payload, "globalEnabled", true)));
        settings.put("game_updates", readBoolean(payload, "game_updates", readBoolean(payload, "gameUpdates", true)));
        settings.put("community_updates", readBoolean(payload, "community_updates", readBoolean(payload, "communityUpdates", true)));
        settings.put("activity_alerts", readBoolean(payload, "activity_alerts", readBoolean(payload, "activityAlerts", false)));

        profile.setNoticePrefJson(writePreferenceJson(settings));
        profile.setUpdateBy(StringUtils.defaultIfBlank(profile.getUsername(), "front-api"));
        gkUserProfileMapper.updateUserProfile(profile);
        return buildNotificationSettings(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> markNotificationRead(Long userId, Long noticeId)
    {
        gkFrontNoticeReadMapper.insertReadRecord(userId, noticeId);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("detail", "已标记为已读");
        return result;
    }

    @Override
    public Map<String, Object> buildLatestClientRelease(String platform, String channel)
    {
        GkClientVersion query = new GkClientVersion();
        query.setPlatform(StringUtils.defaultIfBlank(platform, "android"));
        if (StringUtils.isNotBlank(channel))
        {
            query.setChannel(channel);
        }
        query.setStatus("0");
        List<GkClientVersion> versions = gkClientVersionMapper.selectClientVersionList(query);
        GkClientVersion current = versions.stream()
            .filter(item -> "0".equals(item.getStatus()))
            .filter(item -> "0".equals(item.getIsCurrent()))
            .findFirst()
            .orElse(versions.isEmpty() ? null : versions.get(0));

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("release", current == null ? null : toClientRelease(current));
        result.put("boot_splash", buildBootSplashConfig());
        result.put("remote_notice", buildRemoteNoticeConfig());
        return result;
    }

    @Override
    public Map<String, Object> buildDownloadHubData()
    {
        List<GkClientVersion> versions = selectDownloadHubVersions();
        List<Map<String, Object>> versionCards = versions.stream()
            .map(this::toDownloadHubCard)
            .collect(Collectors.toList());

        Map<String, Object> featured = versionCards.isEmpty() ? null : versionCards.get(0);
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("hero_title", "果壳 GAME 下载中心");
        payload.put("hero_summary", "一页获取 APP 端、网页端与电脑端的最新版本、安装入口和版本说明。");
        payload.put("download_page_url", "/download");
        payload.put("featured", featured);
        payload.put("versions", versionCards);
        payload.put("version_count", versionCards.size());
        payload.put("updated_at", versionCards.isEmpty() ? "" : String.valueOf(featured.get("published_at")));
        return payload;
    }

    @Override
    public Map<String, Object> buildFooterQrConfig()
    {
        return getCachedPublicPayload("footerQr", new Supplier<Map<String, Object>>()
        {
            @Override
            public Map<String, Object> get()
            {
                return buildFooterQrConfigPayload();
            }
        });
    }

    private Map<String, Object> buildFooterQrConfigPayload()
    {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        Map<String, Object> official = new LinkedHashMap<String, Object>();
        official.put("title", normalizeRemoteText(StringUtils.defaultIfBlank(
            sysConfigService.selectConfigByKey(CONFIG_H5_OFFICIAL_QR_TITLE), "官方公众号")));
        official.put("summary", normalizeRemoteText(StringUtils.defaultIfBlank(
            sysConfigService.selectConfigByKey(CONFIG_H5_OFFICIAL_QR_DESC), "扫码关注上新、活动和重点推荐。")));
        official.put("image_url", normalizePublicMediaUrl(StringUtils.defaultIfBlank(
            StringUtils.trimToEmpty(sysConfigService.selectConfigByKey(CONFIG_H5_OFFICIAL_QR_URL)),
            DEFAULT_H5_OFFICIAL_QR_URL)));

        Map<String, Object> operator = new LinkedHashMap<String, Object>();
        operator.put("title", normalizeRemoteText(StringUtils.defaultIfBlank(
            sysConfigService.selectConfigByKey(CONFIG_H5_OPERATOR_QR_TITLE), "运营服务")));
        operator.put("summary", normalizeRemoteText(StringUtils.defaultIfBlank(
            sysConfigService.selectConfigByKey(CONFIG_H5_OPERATOR_QR_DESC), "联系运营，获取合作对接与使用支持。")));
        operator.put("image_url", normalizePublicMediaUrl(sysConfigService.selectConfigByKey(CONFIG_H5_OPERATOR_QR_URL)));

        payload.put("official", official);
        payload.put("operator", operator);
        return payload;
    }

    @Override
    public Map<String, Object> buildWallpaperDiscovery()
    {
        return getCachedWallpaperPayload(GM_WALLPAPER_CACHE_PREFIX + "discovery", new Supplier<Map<String, Object>>()
        {
            @Override
            public Map<String, Object> get()
            {
                return buildWallpaperDiscoveryPayload();
            }
        });
    }

    @Override
    public Map<String, Object> buildWallpaperList(Long categoryId, Integer page, Integer limit)
    {
        final long normalizedCategoryId = categoryId == null ? 0L : Math.max(0L, categoryId.longValue());
        final int normalizedPage = Math.max(1, page == null ? 1 : page.intValue());
        final int normalizedLimit = Math.max(8, Math.min(WALLPAPER_MAX_LIMIT, limit == null ? WALLPAPER_DEFAULT_LIMIT : limit.intValue()));
        final String cacheKey = GM_WALLPAPER_CACHE_PREFIX + "list:" + normalizedCategoryId + ":" + normalizedPage + ":" + normalizedLimit;
        return getCachedWallpaperPayload(cacheKey, new Supplier<Map<String, Object>>()
        {
            @Override
            public Map<String, Object> get()
            {
                return buildWallpaperListPayload(Long.valueOf(normalizedCategoryId), normalizedPage, normalizedLimit);
            }
        });
    }

    private Map<String, Object> buildWallpaperDiscoveryPayload()
    {
        List<Map<String, Object>> categories = fetchWallpaperCategories();
        Map<Long, Map<String, Object>> categoryById = indexWallpaperCategories(categories);
        Map<String, Object> feedPayload = fetchWallpaperImagePayloadV2(null, 1, WALLPAPER_DEFAULT_LIMIT);
        List<Map<String, Object>> items = normalizeWallpaperImages(feedPayload.get("images"), categoryById);
        long total = toLong(feedPayload.get("total")) == null ? items.size() : toLong(feedPayload.get("total")).longValue();
        if (items.isEmpty())
        {
            items = buildWallpaperFallbackItems(Long.valueOf(0L), null, 1, WALLPAPER_DEFAULT_LIMIT);
            total = items.size();
        }

        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("source_name", GM_WALLPAPER_SOURCE_NAME);
        payload.put("source_url", MT_WALLPAPER_SOURCE_URL);
        payload.put("hero_title", "\u7f8e\u56fe");
        payload.put("hero_summary", "");
        payload.put("total_images", Long.valueOf(total));
        payload.put("category_count", Integer.valueOf(categories.size()));
        payload.put("categories", categories);
        payload.put("featured_categories", categories.stream().limit(10).collect(Collectors.toList()));
        payload.put("items", items);
        payload.put("page", Integer.valueOf(1));
        payload.put("page_size", Integer.valueOf(WALLPAPER_DEFAULT_LIMIT));
        payload.put("total_pages", Integer.valueOf(calculateTotalPages(total, WALLPAPER_DEFAULT_LIMIT)));
        payload.put("current_category_id", Long.valueOf(0L));
        payload.put("current_category_name", "全部");
        return payload;
    }

    private Map<String, Object> buildWallpaperListPayload(Long categoryId, int page, int limit)
    {
        List<Map<String, Object>> categories = fetchWallpaperCategories();
        Map<Long, Map<String, Object>> categoryById = indexWallpaperCategories(categories);
        Long normalizedCategoryId = categoryId == null ? Long.valueOf(0L) : Long.valueOf(Math.max(0L, categoryId.longValue()));
        Map<String, Object> feedPayload = fetchWallpaperImagePayloadV2(normalizedCategoryId.longValue() <= 0 ? null : normalizedCategoryId, page, limit);
        List<Map<String, Object>> items = normalizeWallpaperImages(feedPayload.get("images"), categoryById);
        long total = toLong(feedPayload.get("total")) == null ? items.size() : toLong(feedPayload.get("total")).longValue();
        Map<String, Object> currentCategory = normalizedCategoryId.longValue() <= 0
            ? null
            : categoryById.get(normalizedCategoryId);
        if (items.isEmpty())
        {
            items = buildWallpaperFallbackItems(normalizedCategoryId, currentCategory, page, limit);
            total = items.size();
        }
        Integer totalPages = toInteger(feedPayload.get("total_pages"));
        int normalizedTotalPages = totalPages == null ? calculateTotalPages(total, limit) : totalPages.intValue();
        if (!items.isEmpty() && total <= items.size())
        {
            normalizedTotalPages = 1;
        }

        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("source_name", GM_WALLPAPER_SOURCE_NAME);
        payload.put("source_url", MT_WALLPAPER_SOURCE_URL);
        payload.put("categories", categories);
        payload.put("current_category_id", normalizedCategoryId);
        payload.put("current_category_name", currentCategory == null ? "全部" : String.valueOf(currentCategory.get("name")));
        payload.put("items", items);
        payload.put("page", Integer.valueOf(page));
        payload.put("page_size", Integer.valueOf(limit));
        payload.put("total", Long.valueOf(total));
        payload.put("total_pages", Integer.valueOf(normalizedTotalPages));
        return payload;
    }

    private Map<String, Object> getCachedWallpaperPayload(String key, Supplier<Map<String, Object>> loader)
    {
        TimedValue<Map<String, Object>> cached = wallpaperApiCache.get(key);
        if (cached != null && cached.isFresh(WALLPAPER_API_CACHE_TTL_MS))
        {
            return cached.value;
        }
        Map<String, Object> value = loader.get();
        wallpaperApiCache.put(key, new TimedValue<Map<String, Object>>(value));
        return value;
    }

    private List<Map<String, Object>> fetchWallpaperCategories()
    {
        try
        {
            return buildLosiWallpaperCategories();
        }
        catch (Exception ex)
        {
            throw new ServiceException("\u7f8e\u56fe\u6682\u65f6\u4e0d\u53ef\u7528");
        }
    }

    private void addMtWallpaperCategory(List<Map<String, Object>> categories, Set<Long> usedIds, String type, Long remoteId, String name, String path, long count)
    {
        Long id = encodeMtWallpaperCategoryId(type, remoteId);
        if (id == null || usedIds.contains(id))
        {
            return;
        }
        usedIds.add(id);
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", id);
        item.put("name", StringUtils.defaultIfBlank(name, "\u7f8e\u56fe"));
        item.put("count", Long.valueOf(Math.max(0L, count)));
        item.put("path", path);
        categories.add(item);
    }

    private List<Map<String, Object>> buildLosiWallpaperCategories()
    {
        List<Map<String, Object>> categories = new ArrayList<Map<String, Object>>();
        categories.add(buildLosiCategory(0L, "\u9996\u9875", ""));
        categories.add(buildLosiCategory(1L, "\u6700\u65b0", "category/acg"));
        categories.add(buildLosiCategory(2L, "\u968f\u673a", ""));
        return categories;
    }

    private Map<String, Object> buildLosiCategory(Long id, String name, String path)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", id);
        item.put("name", name);
        item.put("count", Long.valueOf(0L));
        item.put("path", path);
        return item;
    }

    private List<Map<String, Object>> fetchGuomanWallpaperCategories() throws IOException
    {
        String responseText = fetchRemoteText(buildGuomanApiUrl("action=get_categories"));
        Object payload = OBJECT_MAPPER.readValue(responseText, Object.class);
        List<Map<String, Object>> categories = new ArrayList<Map<String, Object>>();
        if (!(payload instanceof List))
        {
            return categories;
        }

        Set<Long> usedIds = new LinkedHashSet<Long>();
        for (Object row : (List<?>) payload)
        {
            if (!(row instanceof Map))
            {
                continue;
            }
            Map<?, ?> raw = (Map<?, ?>) row;
            Long id = toLong(raw.get("id"));
            if (id == null || id.longValue() <= 0L || usedIds.contains(id))
            {
                continue;
            }
            usedIds.add(id);

            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", id);
            item.put("name", StringUtils.defaultIfBlank(StringUtils.trimToEmpty(String.valueOf(raw.get("name"))), "\u6bcf\u65e5\u7f8e\u56fe"));
            Long count = toLong(raw.get("count"));
            item.put("count", Long.valueOf(count == null ? 0L : Math.max(0L, count.longValue())));
            item.put("path", String.valueOf(id));
            categories.add(item);
        }
        return categories;
    }

    private Long encodeMtWallpaperCategoryId(String type, Long remoteId)
    {
        if (remoteId == null || remoteId.longValue() <= 0L)
        {
            return null;
        }
        long prefix = "category".equalsIgnoreCase(type) ? 200000L : 100000L;
        return Long.valueOf(prefix + remoteId.longValue());
    }

    private Map<Long, Map<String, Object>> indexWallpaperCategories(List<Map<String, Object>> categories)
    {
        Map<Long, Map<String, Object>> result = new LinkedHashMap<Long, Map<String, Object>>();
        for (Map<String, Object> item : categories)
        {
            Long id = toLong(item.get("id"));
            if (id != null)
            {
                result.put(id, item);
            }
        }
        return result;
    }

    private Map<String, Object> fetchWallpaperImagePayload(Long categoryId, int page, int limit)
    {
        try
        {
            List<Map<String, Object>> categories = fetchWallpaperCategories();
            String path = resolveMtWallpaperPath(categoryId, categories);
            String pagePath = buildMtWallpaperPagePath(path, page);
            String responseText = fetchRemoteText(MT_WALLPAPER_SOURCE_URL + pagePath);
            long currentCategoryId = categoryId == null || categoryId.longValue() <= 0L ? 0L : categoryId.longValue();
            List<Map<String, Object>> images = new ArrayList<Map<String, Object>>();
            Matcher matcher = MT_CARD_PATTERN.matcher(responseText);
            int index = 0;
            while (matcher.find() && images.size() < limit)
            {
                String detailUrl = absoluteMtUrl(matcher.group(1));
                String imageUrl = absoluteMtUrl(matcher.group(2));
                String title = cleanHtml(matcher.group(3));
                if (StringUtils.isBlank(imageUrl))
                {
                    continue;
                }
                Map<String, Object> item = new LinkedHashMap<String, Object>();
                item.put("id", Long.valueOf(Math.abs((detailUrl + ":" + imageUrl).hashCode()) + (page * 1000L) + index));
                item.put("class_id", Long.valueOf(currentCategoryId));
                item.put("url", imageUrl);
                item.put("download_url", imageUrl);
                item.put("name", StringUtils.defaultIfBlank(title, "\u7f8e\u56fe"));
                item.put("detail_url", detailUrl);
                List<String> detailImages = fetchMtDetailImages(detailUrl, imageUrl);
                item.put("image_urls", detailImages);
                if (!detailImages.isEmpty())
                {
                    item.put("url", detailImages.get(0));
                    item.put("download_url", detailImages.get(0));
                }
                item.put("count", Long.valueOf(0L));
                images.add(item);
                index++;
            }

            long total = readMtTotal(responseText);
            int totalPages = readMtTotalPages(responseText);
            if (total <= 0L)
            {
                total = totalPages > 1 ? (long) totalPages * limit : images.size();
            }
            if (total > 0L)
            {
                totalPages = Math.max(totalPages, calculateTotalPages(total, Math.max(1, images.isEmpty() ? limit : images.size())));
            }
            Map<String, Object> payload = new LinkedHashMap<String, Object>();
            payload.put("images", images);
            payload.put("total", Long.valueOf(total));
            payload.put("page", Integer.valueOf(page));
            payload.put("page_size", Integer.valueOf(limit));
            payload.put("total_pages", Integer.valueOf(totalPages));
            return payload;
        }
        catch (Exception ex)
        {
            throw new ServiceException("\u7f8e\u56fe\u6682\u65f6\u4e0d\u53ef\u7528");
        }
    }

    private String resolveMtWallpaperPath(Long categoryId, List<Map<String, Object>> categories)
    {
        if (categoryId == null || categoryId.longValue() <= 0L)
        {
            return MT_WALLPAPER_DEFAULT_PATH;
        }
        for (Map<String, Object> category : categories)
        {
            Long id = toLong(category.get("id"));
            if (id != null && id.longValue() == categoryId.longValue())
            {
                String path = StringUtils.trimToEmpty(String.valueOf(category.get("path")));
                if (StringUtils.isNotBlank(path))
                {
                    return path;
                }
            }
        }
        return MT_WALLPAPER_DEFAULT_PATH;
    }

    private Map<String, Object> fetchWallpaperImagePayloadV2(Long categoryId, int page, int limit)
    {
        try
        {
            return fetchLosiWallpaperImagePayload(categoryId, page, limit);
        }
        catch (Exception ex)
        {
            throw new ServiceException("Wallpaper source unavailable");
        }
    }

    private String fetchMtSearchText(String keyword, int page) throws IOException
    {
        String encodedKeyword = URLEncoder.encode(StringUtils.defaultIfBlank(keyword, "\u4e8c\u6b21\u5143"), StandardCharsets.UTF_8.name());
        return fetchRemoteText(MT_WALLPAPER_SOURCE_URL + "search.php?q=" + encodedKeyword + "&page=" + Math.max(1, page));
    }

    private Map<String, Object> fetchLosiWallpaperImagePayload(Long categoryId, int page, int limit) throws IOException
    {
        long currentCategoryId = categoryId == null ? 0L : Math.max(0L, categoryId.longValue());
        String responseText = fetchRemoteText(buildLosiPageUrl(currentCategoryId, page));
        List<Map<String, Object>> images = parseLosiImages(responseText, currentCategoryId, page, limit);
        if (currentCategoryId == 2L && images.size() > 1)
        {
            Collections.shuffle(images);
        }
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("images", images);
        result.put("total", Long.valueOf(Math.max(images.size(), page * Math.max(1, limit))));
        result.put("page", Integer.valueOf(Math.max(1, page)));
        result.put("page_size", Integer.valueOf(Math.max(1, limit)));
        result.put("total_pages", Integer.valueOf(Math.max(1, page + (images.size() >= limit ? 1 : 0))));
        return result;
    }

    private String buildLosiPageUrl(long categoryId, int page)
    {
        String base = categoryId == 1L ? MT_WALLPAPER_SOURCE_URL + "category/acg" : MT_WALLPAPER_SOURCE_URL;
        int normalizedPage = Math.max(1, page);
        if (normalizedPage <= 1)
        {
            return base;
        }
        return base.endsWith("/") ? base + "page/" + normalizedPage : base + "/page/" + normalizedPage;
    }

    private List<Map<String, Object>> parseLosiImages(String html, long categoryId, int page, int limit)
    {
        List<Map<String, Object>> images = new ArrayList<Map<String, Object>>();
        Matcher matcher = LOSI_IMAGE_ITEM_PATTERN.matcher(StringUtils.defaultString(html));
        int index = 0;
        while (matcher.find() && images.size() < limit)
        {
            String rawJson = cleanHtml(matcher.group(1));
            String imageUrl = absoluteMtUrl(matcher.group(2));
            String title = "\u7cbe\u9009\u7f8e\u56fe";
            String fullUrl = imageUrl;
            String detailUrl = MT_WALLPAPER_SOURCE_URL;
            Long id = null;
            try
            {
                Map<String, Object> info = OBJECT_MAPPER.readValue(rawJson, new TypeReference<Map<String, Object>>() {});
                id = toLong(info.get("id"));
                title = StringUtils.defaultIfBlank(StringUtils.trimToEmpty(String.valueOf(info.get("title"))), title);
                detailUrl = StringUtils.defaultIfBlank(StringUtils.trimToEmpty(String.valueOf(info.get("link"))), detailUrl);
                String parsedFullUrl = decodeLosiImageUrl(StringUtils.trimToEmpty(String.valueOf(info.get("fullUrl"))));
                String parsedLargeUrl = decodeLosiImageUrl(StringUtils.trimToEmpty(String.valueOf(info.get("largeUrl"))));
                fullUrl = StringUtils.defaultIfBlank(parsedFullUrl, StringUtils.defaultIfBlank(parsedLargeUrl, imageUrl));
            }
            catch (Exception ex)
            {
                log.debug("Parse losi image info failed", ex);
            }
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", id == null ? Long.valueOf(Math.abs((imageUrl + ":" + page + ":" + index).hashCode())) : id);
            item.put("class_id", Long.valueOf(categoryId));
            item.put("url", imageUrl);
            item.put("download_url", fullUrl);
            item.put("name", title);
            item.put("detail_url", detailUrl);
            item.put("image_urls", normalizeImageUrlList(null, fullUrl));
            item.put("count", Long.valueOf(0L));
            images.add(item);
            index++;
        }
        return images;
    }

    private String decodeLosiImageUrl(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return "";
        }
        String trimmed = StringUtils.trimToEmpty(value);
        if (trimmed.startsWith("bcenc:"))
        {
            try
            {
                byte[] decoded = java.util.Base64.getDecoder().decode(trimmed.substring(6));
                return absoluteMtUrl(new String(decoded, StandardCharsets.UTF_8));
            }
            catch (Exception ex)
            {
                return "";
            }
        }
        return absoluteMtUrl(trimmed);
    }

    private Map<String, Object> fetchGuomanWallpaperImagePayload(Long categoryId, int page, int limit) throws IOException
    {
        long currentCategoryId = categoryId == null || categoryId.longValue() <= 0L ? 0L : categoryId.longValue();
        String action = currentCategoryId > 0L ? "get_images" : "get_all_images";
        StringBuilder query = new StringBuilder();
        query.append("action=").append(action);
        if (currentCategoryId > 0L)
        {
            query.append("&category_id=").append(currentCategoryId);
        }
        query.append("&page=").append(Math.max(1, page));
        query.append("&limit=").append(Math.max(1, limit));

        String responseText = fetchRemoteText(buildGuomanApiUrl(query.toString()));
        Map<String, Object> payload = OBJECT_MAPPER.readValue(responseText, new TypeReference<Map<String, Object>>() {});
        Object sourceImages = payload.get("images");
        List<Map<String, Object>> images = new ArrayList<Map<String, Object>>();
        if (sourceImages instanceof List)
        {
            for (Object row : (List<?>) sourceImages)
            {
                if (!(row instanceof Map))
                {
                    continue;
                }
                Map<?, ?> raw = (Map<?, ?>) row;
                String imageUrl = absoluteMtUrl(StringUtils.trimToEmpty(String.valueOf(raw.get("url"))));
                Long id = toLong(raw.get("id"));
                if (id == null || StringUtils.isBlank(imageUrl))
                {
                    continue;
                }

                Long rawCategoryId = toLong(raw.get("class_id"));
                Map<String, Object> item = new LinkedHashMap<String, Object>();
                item.put("id", id);
                item.put("class_id", rawCategoryId == null ? Long.valueOf(currentCategoryId) : rawCategoryId);
                item.put("url", imageUrl);
                item.put("download_url", imageUrl);
                item.put("name", StringUtils.defaultIfBlank(StringUtils.trimToEmpty(String.valueOf(raw.get("name"))), "\u6bcf\u65e5\u7f8e\u56fe"));
                item.put("detail_url", MT_WALLPAPER_SOURCE_URL);
                item.put("image_urls", normalizeImageUrlList(null, imageUrl));
                Long count = toLong(raw.get("count"));
                item.put("count", Long.valueOf(count == null ? 0L : Math.max(0L, count.longValue())));
                images.add(item);
            }
        }

        Long total = toLong(payload.get("total"));
        long normalizedTotal = total == null
            ? Math.max(0L, (long) (Math.max(1, page) - 1) * Math.max(1, limit)) + images.size()
            : total.longValue();

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("images", images);
        result.put("total", Long.valueOf(normalizedTotal));
        result.put("page", Integer.valueOf(Math.max(1, page)));
        result.put("page_size", Integer.valueOf(Math.max(1, limit)));
        result.put("total_pages", Integer.valueOf(calculateTotalPages(normalizedTotal, Math.max(1, limit))));
        return result;
    }

    private String buildGuomanApiUrl(String query)
    {
        String normalizedQuery = StringUtils.trimToEmpty(query);
        return MT_WALLPAPER_SOURCE_URL + GM_WALLPAPER_API_PATH + (StringUtils.isBlank(normalizedQuery) ? "" : "?" + normalizedQuery);
    }

    private List<Map<String, Object>> fetchMtRssItems(Long categoryId, long currentCategoryId, int limit)
    {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        String feedPath = buildMtRssFeedPath(categoryId);
        try
        {
            String responseText = fetchRemoteText(MT_WALLPAPER_SOURCE_URL + feedPath);
            Matcher itemMatcher = MT_RSS_ITEM_PATTERN.matcher(StringUtils.defaultString(responseText));
            int index = 0;
            while (itemMatcher.find() && result.size() < limit)
            {
                String itemHtml = itemMatcher.group();
                String title = decodeXmlText(firstMtRssValue(MT_RSS_TITLE_PATTERN, itemHtml));
                String detailUrl = absoluteMtUrl(decodeXmlText(firstMtRssValue(MT_RSS_LINK_PATTERN, itemHtml)));
                String description = decodeXmlText(firstMtRssValue(MT_RSS_DESCRIPTION_PATTERN, itemHtml));
                LinkedHashSet<String> imageSet = new LinkedHashSet<String>();
                collectMtPatternImages(MT_DETAIL_IMAGE_PATTERN, description, imageSet);
                if (imageSet.isEmpty())
                {
                    continue;
                }
                List<String> imageUrls = new ArrayList<String>(imageSet);
                Map<String, Object> item = new LinkedHashMap<String, Object>();
                item.put("id", Long.valueOf(Math.abs((detailUrl + ":" + imageUrls.get(0)).hashCode()) + (index * 1000L)));
                item.put("class_id", Long.valueOf(currentCategoryId));
                item.put("url", imageUrls.get(0));
                item.put("download_url", imageUrls.get(0));
                item.put("name", StringUtils.defaultIfBlank(title, "\u6bcf\u65e5\u7f8e\u56fe"));
                item.put("detail_url", detailUrl);
                item.put("image_urls", imageUrls);
                item.put("count", Long.valueOf(0L));
                result.add(item);
                index++;
            }
        }
        catch (Exception ex)
        {
            log.debug("Fetch mt123 rss images failed: {}", feedPath, ex);
        }
        return result;
    }

    private String buildMtRssFeedPath(Long categoryId)
    {
        long id = categoryId == null || categoryId.longValue() <= 0L ? 0L : categoryId.longValue();
        if (id == 100048L)
        {
            return "feed.php?tags=48";
        }
        if (id == 100002L)
        {
            return "feed.php?tags=2";
        }
        if (id == 100001L)
        {
            return "feed.php?tags=1";
        }
        if (id == 100003L)
        {
            return "feed.php?tags=3";
        }
        if (id == 100089L)
        {
            return "feed.php?tags=89";
        }
        if (id == 200004L)
        {
            return "feed.php?cate=4";
        }
        if (id == 200005L)
        {
            return "feed.php?cate=5";
        }
        if (id == 200029L)
        {
            return "feed.php?cate=29";
        }
        return "feed.php";
    }

    private String firstMtRssValue(Pattern pattern, String itemHtml)
    {
        Matcher matcher = pattern.matcher(StringUtils.defaultString(itemHtml));
        return matcher.find() ? matcher.group(1) : "";
    }

    private String decodeXmlText(String value)
    {
        return StringUtils.trimToEmpty(value)
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#34;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&amp;", "&");
    }

    private String wallpaperSearchKeyword(long categoryId)
    {
        if (categoryId == 100002L)
        {
            return "\u624b\u673a\u58c1\u7eb8";
        }
        if (categoryId == 100001L)
        {
            return "\u7535\u8111\u58c1\u7eb8";
        }
        if (categoryId == 200004L)
        {
            return "\u56fd\u6f2b\u58c1\u7eb8";
        }
        if (categoryId == 200005L)
        {
            return "\u6e38\u620f\u58c1\u7eb8";
        }
        if (categoryId == 200029L)
        {
            return "\u7cbe\u9009";
        }
        if (categoryId == 100089L)
        {
            return "\u8d85\u9ad8\u6e05";
        }
        if (categoryId == 100048L)
        {
            return "\u624b\u529e";
        }
        return "\u4e8c\u6b21\u5143";
    }

    private List<Map<String, Object>> parseMtListItems(String html, long currentCategoryId, int page, int limit, boolean fetchDetails)
    {
        List<Map<String, Object>> images = new ArrayList<Map<String, Object>>();
        Matcher matcher = MT_CARD_PATTERN.matcher(StringUtils.defaultString(html));
        int index = 0;
        while (matcher.find() && images.size() < limit)
        {
            String detailUrl = absoluteMtUrl(matcher.group(1));
            String imageUrl = absoluteMtUrl(matcher.group(2));
            String title = cleanHtml(matcher.group(3)).replaceAll("(?i)</?strong>", "");
            if (StringUtils.isBlank(imageUrl))
            {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", Long.valueOf(Math.abs((detailUrl + ":" + imageUrl).hashCode()) + (page * 1000L) + index));
            item.put("class_id", Long.valueOf(currentCategoryId));
            item.put("url", imageUrl);
            item.put("download_url", imageUrl);
            item.put("name", StringUtils.defaultIfBlank(title, "\u6bcf\u65e5\u7f8e\u56fe"));
            item.put("detail_url", detailUrl);
            List<String> detailImages = fetchDetails ? fetchMtDetailImages(detailUrl, imageUrl) : normalizeImageUrlList(null, imageUrl);
            item.put("image_urls", detailImages);
            if (!detailImages.isEmpty())
            {
                item.put("url", detailImages.get(0));
                item.put("download_url", detailImages.get(0));
            }
            item.put("count", Long.valueOf(0L));
            images.add(item);
            index++;
        }
        return images;
    }

    private String buildMtWallpaperPagePath(String path, int page)
    {
        String normalized = StringUtils.defaultIfBlank(path, MT_WALLPAPER_DEFAULT_PATH);
        if (page <= 1)
        {
            return normalized;
        }
        return normalized.replace(".html", "_" + page + ".html");
    }

    private String absoluteMtUrl(String url)
    {
        String value = StringUtils.trimToEmpty(url).replace("&amp;", "&");
        if (StringUtils.isBlank(value))
        {
            return "";
        }
        if (value.startsWith("//"))
        {
            return "https:" + value;
        }
        if (value.startsWith("http://") || value.startsWith("https://"))
        {
            return value;
        }
        if (value.startsWith("/"))
        {
            return MT_WALLPAPER_SOURCE_URL.substring(0, MT_WALLPAPER_SOURCE_URL.length() - 1) + value;
        }
        return MT_WALLPAPER_SOURCE_URL + value;
    }

    private long readMtTotal(String html)
    {
        Matcher utf8Matcher = Pattern.compile(String.valueOf((char) 0x5171) + "\\s*(\\d+)\\s*" + String.valueOf((char) 0x5957), Pattern.CASE_INSENSITIVE).matcher(StringUtils.defaultString(html));
        if (utf8Matcher.find())
        {
            Long total = toLong(utf8Matcher.group(1));
            return total == null ? 0L : total.longValue();
        }
        Matcher matcher = MT_TOTAL_PATTERN.matcher(StringUtils.defaultString(html));
        if (matcher.find())
        {
            Long total = toLong(matcher.group(1));
            return total == null ? 0L : total.longValue();
        }
        return 0L;
    }

    private int readMtTotalPages(String html)
    {
        Matcher matcher = MT_PAGE_PATTERN.matcher(StringUtils.defaultString(html));
        int max = 1;
        while (matcher.find())
        {
            Integer page = toInteger(matcher.group(2));
            if (page != null)
            {
                max = Math.max(max, page.intValue());
            }
        }
        Matcher searchMatcher = MT_SEARCH_PAGE_PATTERN.matcher(StringUtils.defaultString(html));
        while (searchMatcher.find())
        {
            Integer page = toInteger(searchMatcher.group(1));
            if (page != null)
            {
                max = Math.max(max, page.intValue());
            }
        }
        return max;
    }

    private List<String> fetchMtDetailImages(String detailUrl, String fallbackImage)
    {
        LinkedHashSet<String> images = new LinkedHashSet<String>();
        if (StringUtils.isBlank(detailUrl))
        {
            if (StringUtils.isNotBlank(fallbackImage))
            {
                images.add(absoluteMtUrl(fallbackImage));
            }
            return new ArrayList<String>(images);
        }
        try
        {
            String html = fetchRemoteText(detailUrl);
            collectMtJsonLdImages(html, images);
            collectMtJsonImages(html, images);
            collectMtPatternImages(MT_DETAIL_LIGHTBOX_PATTERN, html, images);
            collectMtPatternImages(MT_DETAIL_IMAGE_PATTERN, html, images);
        }
        catch (Exception ex)
        {
            log.debug("Fetch mt123 detail images failed: {}", detailUrl, ex);
        }
        if (images.isEmpty() && StringUtils.isNotBlank(fallbackImage))
        {
            images.add(absoluteMtUrl(fallbackImage));
        }
        return new ArrayList<String>(images).stream()
            .filter(StringUtils::isNotBlank)
            .limit(12)
            .collect(Collectors.toList());
    }

    private void collectMtJsonLdImages(String html, Set<String> images)
    {
        Matcher matcher = MT_JSON_LD_PATTERN.matcher(StringUtils.defaultString(html));
        while (matcher.find())
        {
            String json = StringUtils.trimToEmpty(matcher.group(1));
            if (StringUtils.isBlank(json))
            {
                continue;
            }
            try
            {
                Map<String, Object> payload = OBJECT_MAPPER.readValue(json, new TypeReference<Map<String, Object>>() {});
                Object imageSource = payload.get("images");
                if (imageSource == null)
                {
                    imageSource = payload.get("image");
                }
                collectMtImageObject(imageSource, images);
            }
            catch (Exception ex)
            {
                log.debug("Parse mt123 json-ld images failed", ex);
            }
        }
    }

    private void collectMtImageObject(Object source, Set<String> images)
    {
        if (source instanceof List)
        {
            for (Object entry : (List<?>) source)
            {
                collectMtImageObject(entry, images);
            }
            return;
        }
        if (source instanceof Map)
        {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) source;
            collectMtImageObject(map.get("url"), images);
            return;
        }
        String imageUrl = StringUtils.trimToEmpty(String.valueOf(source));
        if (StringUtils.contains(imageUrl, "/zb_users/upload/"))
        {
            images.add(absoluteMtUrl(imageUrl));
        }
    }

    private void collectMtJsonImages(String html, Set<String> images)
    {
        Matcher blockMatcher = MT_DETAIL_JSON_IMAGES_PATTERN.matcher(StringUtils.defaultString(html));
        while (blockMatcher.find())
        {
            Matcher imageMatcher = JSON_STRING_PATTERN.matcher(blockMatcher.group(1));
            while (imageMatcher.find())
            {
                String imageUrl = unescapeJsonString(imageMatcher.group(1));
                if (StringUtils.contains(imageUrl, "/zb_users/upload/"))
                {
                    images.add(absoluteMtUrl(imageUrl));
                }
            }
        }
    }

    private void collectMtPatternImages(Pattern pattern, String html, Set<String> images)
    {
        Matcher matcher = pattern.matcher(StringUtils.defaultString(html));
        while (matcher.find())
        {
            String imageUrl = matcher.group(1);
            if (StringUtils.contains(imageUrl, "/zb_users/upload/"))
            {
                images.add(absoluteMtUrl(imageUrl));
            }
        }
    }

    private String unescapeJsonString(String value)
    {
        return StringUtils.defaultString(value)
            .replace("\\/", "/")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\");
    }

    private String cleanHtml(String text)
    {
        return StringUtils.trimToEmpty(text)
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">");
    }

    private List<Map<String, Object>> normalizeWallpaperImages(Object source, Map<Long, Map<String, Object>> categoryById)
    {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        if (!(source instanceof List))
        {
            return result;
        }
        List<?> rows = (List<?>) source;
        for (Object row : rows)
        {
            if (!(row instanceof Map))
            {
                continue;
            }
            Map<?, ?> raw = (Map<?, ?>) row;
            Long id = toLong(raw.get("id"));
            Long categoryId = toLong(raw.get("class_id"));
            String imageUrl = StringUtils.trimToEmpty(String.valueOf(raw.get("url")));
            String title = StringUtils.trimToEmpty(String.valueOf(raw.get("name")));
            if (id == null || StringUtils.isBlank(imageUrl))
            {
                continue;
            }
            Map<String, Object> category = categoryId == null ? null : categoryById.get(categoryId);
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", id);
            item.put("title", StringUtils.defaultIfBlank(title, "\u7f8e\u56fe"));
            item.put("image_url", imageUrl);
            item.put("download_url", StringUtils.defaultIfBlank(StringUtils.trimToEmpty(String.valueOf(raw.get("download_url"))), imageUrl));
            List<String> imageUrls = normalizeImageUrlList(raw.get("image_urls"), imageUrl);
            item.put("image_urls", imageUrls);
            item.put("image_count", Integer.valueOf(imageUrls.size()));
            item.put("detail_url", StringUtils.trimToEmpty(String.valueOf(raw.get("detail_url"))));
            item.put("category_id", categoryId);
            item.put("category_name", category == null ? "" : String.valueOf(category.get("name")));
            item.put("views", Long.valueOf(toLong(raw.get("count")) == null ? 0L : toLong(raw.get("count")).longValue()));
            result.add(item);
        }
        return result;
    }

    private List<Map<String, Object>> filterWallpaperItemsForCategory(List<Map<String, Object>> items, long categoryId)
    {
        if (items == null || items.isEmpty() || categoryId <= 0L)
        {
            return items == null ? Collections.<Map<String, Object>>emptyList() : items;
        }
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> item : items)
        {
            if (wallpaperContentMatchesCategory(item, categoryId))
            {
                result.add(item);
            }
        }
        return result;
    }

    private boolean wallpaperContentMatchesCategory(Map<String, Object> item, long categoryId)
    {
        if (item == null || categoryId <= 0L)
        {
            return false;
        }
        String detailUrl = StringUtils.defaultString(String.valueOf(item.get("detail_url")));
        if (wallpaperFallbackCategoryIds(detailUrl).contains(Long.valueOf(categoryId)))
        {
            return true;
        }
        String title = StringUtils.defaultString(String.valueOf(item.get("title"))).toLowerCase(Locale.ROOT);
        for (String keyword : wallpaperCategoryKeywordsUtf8(categoryId))
        {
            if (StringUtils.isNotBlank(keyword) && title.contains(keyword.toLowerCase(Locale.ROOT)))
            {
                return true;
            }
        }
        return false;
    }

    private List<Map<String, Object>> buildWallpaperFallbackItems(Long categoryId, Map<String, Object> currentCategory, int page, int limit)
    {
        long normalizedCategoryId = categoryId == null ? 0L : Math.max(0L, categoryId.longValue());
        List<Map<String, Object>> sourceItems = new ArrayList<Map<String, Object>>();
        if (normalizedCategoryId <= 0L)
        {
            appendUniqueWallpaperItems(sourceItems, selectWallpaperFallbackSourceItems(readCachedWallpaperItems(), categoryId, limit));
        }
        appendUniqueWallpaperItems(sourceItems, selectWallpaperFallbackSourceItems(buildStaticWallpaperFallbackItems(), categoryId, limit));
        if (sourceItems.isEmpty() && normalizedCategoryId <= 0L)
        {
            sourceItems = buildStaticWallpaperFallbackItems();
        }
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        if (sourceItems.isEmpty())
        {
            return result;
        }
        String categoryName = currentCategory == null ? "" : StringUtils.defaultString(String.valueOf(currentCategory.get("name")));
        int start = Math.max(0, page - 1) * limit;
        if (start >= sourceItems.size())
        {
            start = 0;
        }
        int fallbackLimit = Math.min(limit, sourceItems.size() - start);
        for (int index = 0; index < fallbackLimit; index++)
        {
            Map<String, Object> source = sourceItems.get(start + index);
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            String title = StringUtils.defaultIfBlank(String.valueOf(source.get("title")), "\u7f8e\u56fe");
            String imageUrl = StringUtils.defaultIfBlank(String.valueOf(source.get("image_url")), String.valueOf(source.get("download_url")));
            List<String> imageUrls = normalizeImageUrlList(source.get("image_urls"), imageUrl);
            if (imageUrls.isEmpty() || StringUtils.isBlank(imageUrl))
            {
                continue;
            }
            item.put("id", Long.valueOf(Math.abs((String.valueOf(source.get("id")) + ":" + normalizedCategoryId + ":" + page + ":" + index).hashCode())));
            item.put("title", title);
            item.put("image_url", imageUrls.get(0));
            item.put("download_url", imageUrls.get(0));
            item.put("image_urls", imageUrls);
            item.put("image_count", Integer.valueOf(imageUrls.size()));
            item.put("detail_url", StringUtils.defaultString(String.valueOf(source.get("detail_url"))));
            item.put("category_id", Long.valueOf(normalizedCategoryId));
            item.put("category_name", categoryName);
            item.put("views", Long.valueOf(0L));
            result.add(item);
        }
        return result;
    }

    private void appendUniqueWallpaperItems(List<Map<String, Object>> target, List<Map<String, Object>> source)
    {
        if (target == null || source == null || source.isEmpty())
        {
            return;
        }
        Set<String> exists = new HashSet<String>();
        for (Map<String, Object> item : target)
        {
            exists.add(wallpaperItemUniqueKey(item));
        }
        for (Map<String, Object> item : source)
        {
            String key = wallpaperItemUniqueKey(item);
            if (!exists.contains(key))
            {
                target.add(item);
                exists.add(key);
            }
        }
    }

    private String wallpaperItemUniqueKey(Map<String, Object> item)
    {
        if (item == null)
        {
            return "";
        }
        String detailUrl = StringUtils.trimToEmpty(String.valueOf(item.get("detail_url")));
        if (StringUtils.isNotBlank(detailUrl))
        {
            return "detail:" + detailUrl;
        }
        String imageUrl = StringUtils.trimToEmpty(String.valueOf(item.get("image_url")));
        if (StringUtils.isNotBlank(imageUrl))
        {
            return "image:" + imageUrl;
        }
        return "title:" + StringUtils.trimToEmpty(String.valueOf(item.get("title")));
    }

    private List<Map<String, Object>> selectWallpaperFallbackSourceItems(List<Map<String, Object>> sourceItems, Long categoryId, int limit)
    {
        if (sourceItems == null || sourceItems.isEmpty())
        {
            return Collections.emptyList();
        }
        final long normalizedCategoryId = categoryId == null ? 0L : Math.max(0L, categoryId.longValue());
        if (normalizedCategoryId <= 0L)
        {
            return sourceItems;
        }

        List<Map<String, Object>> ranked = new ArrayList<Map<String, Object>>(sourceItems);
        Collections.sort(ranked, new Comparator<Map<String, Object>>()
        {
            @Override
            public int compare(Map<String, Object> left, Map<String, Object> right)
            {
                int rightScore = scoreWallpaperFallbackItem(right, normalizedCategoryId);
                int leftScore = scoreWallpaperFallbackItem(left, normalizedCategoryId);
                if (rightScore != leftScore)
                {
                    return rightScore - leftScore;
                }
                int rightImages = toInteger(right.get("image_count")) == null ? 0 : toInteger(right.get("image_count")).intValue();
                int leftImages = toInteger(left.get("image_count")) == null ? 0 : toInteger(left.get("image_count")).intValue();
                return rightImages - leftImages;
            }
        });

        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> item : ranked)
        {
            if (scoreWallpaperFallbackItem(item, normalizedCategoryId) > 0)
            {
                result.add(item);
            }
        }

        return result;
    }

    private int scoreWallpaperFallbackItem(Map<String, Object> item, long categoryId)
    {
        if (wallpaperFallbackMatchesCategory(item, categoryId))
        {
            return 1000;
        }
        String title = StringUtils.defaultString(String.valueOf(item == null ? "" : item.get("title"))).toLowerCase(Locale.ROOT);
        int score = 0;
        for (String keyword : wallpaperCategoryKeywords(categoryId))
        {
            if (StringUtils.isNotBlank(keyword) && title.contains(keyword.toLowerCase(Locale.ROOT)))
            {
                score += 10;
            }
        }
        Integer imageCount = toInteger(item == null ? null : item.get("image_count"));
        if (score > 0 && imageCount != null && imageCount.intValue() >= 4)
        {
            score += 1;
        }
        return score;
    }

    private boolean wallpaperFallbackMatchesCategory(Map<String, Object> item, long categoryId)
    {
        if (item == null || categoryId <= 0L)
        {
            return false;
        }
        Object raw = item.get("fallback_category_ids");
        if (raw instanceof List)
        {
            for (Object value : (List<?>) raw)
            {
                Long id = toLong(value);
                if (id != null && id.longValue() == categoryId)
                {
                    return true;
                }
            }
        }
        Long itemCategoryId = toLong(item.get("category_id"));
        return itemCategoryId != null && itemCategoryId.longValue() == categoryId;
    }

    private String[] wallpaperCategoryKeywords(long categoryId)
    {
        if (categoryId == 100003L)
        {
            return new String[] {"二次元", "动漫", "漫画", "ai", "少女", "女孩"};
        }
        if (categoryId == 100002L)
        {
            return new String[] {"手机", "竖屏", "手游", "壁纸"};
        }
        if (categoryId == 100001L)
        {
            return new String[] {"电脑", "桌面", "高清", "4k"};
        }
        if (categoryId == 200004L)
        {
            return new String[] {"国漫", "明日方舟", "王者荣耀", "鸣潮", "原神", "崩坏"};
        }
        if (categoryId == 200005L)
        {
            return new String[] {"游戏", "王者", "原神", "鸣潮", "崩坏", "明日方舟", "手游", "英雄"};
        }
        if (categoryId == 200029L)
        {
            return new String[] {"精选", "唯美", "高清", "套图", "好看"};
        }
        if (categoryId == 100089L)
        {
            return new String[] {"超高清", "高清", "4k", "电脑", "桌面"};
        }
        if (categoryId == 100048L)
        {
            return new String[] {"手办", "模型", "cos", "玩偶"};
        }
        return new String[0];
    }

    private String[] wallpaperCategoryKeywordsUtf8(long categoryId)
    {
        if (categoryId == 100003L)
        {
            return new String[] {"\u4e8c\u6b21\u5143", "\u52a8\u6f2b", "\u6f2b\u753b", "ai", "\u5c11\u5973", "\u5973\u5b69"};
        }
        if (categoryId == 100002L)
        {
            return new String[] {"\u624b\u673a", "\u7ad6\u5c4f", "\u624b\u6e38"};
        }
        if (categoryId == 100001L)
        {
            return new String[] {"\u7535\u8111", "\u684c\u9762", "4k"};
        }
        if (categoryId == 200004L)
        {
            return new String[] {"\u56fd\u6f2b", "\u660e\u65e5\u65b9\u821f", "\u738b\u8005\u8363\u8000", "\u9e23\u6f6e", "\u539f\u795e", "\u5d29\u574f"};
        }
        if (categoryId == 200005L)
        {
            return new String[] {"\u6e38\u620f", "\u738b\u8005", "\u539f\u795e", "\u9e23\u6f6e", "\u5d29\u574f", "\u660e\u65e5\u65b9\u821f", "\u624b\u6e38", "\u82f1\u96c4"};
        }
        if (categoryId == 200029L)
        {
            return new String[] {"\u7cbe\u9009", "\u552f\u7f8e", "\u5957\u56fe", "\u597d\u770b"};
        }
        if (categoryId == 100089L)
        {
            return new String[] {"\u8d85\u9ad8\u6e05", "4k", "\u7535\u8111", "\u684c\u9762"};
        }
        if (categoryId == 100048L)
        {
            return new String[] {"\u624b\u529e", "\u6a21\u578b", "cos", "\u73a9\u5076"};
        }
        return new String[0];
    }

    private List<Map<String, Object>> readCachedWallpaperItems()
    {
        TimedValue<Map<String, Object>> cached = wallpaperApiCache.get("discovery");
        if (cached == null || cached.value == null || !(cached.value.get("items") instanceof List))
        {
            return Collections.emptyList();
        }
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Object row : (List<?>) cached.value.get("items"))
        {
            if (row instanceof Map)
            {
                @SuppressWarnings("unchecked")
                Map<String, Object> item = (Map<String, Object>) row;
                result.add(item);
            }
        }
        return result;
    }

    private List<Map<String, Object>> buildGuomanStaticWallpaperFallbackItems()
    {
        String[][] seeds = new String[][] {
            {"\u56fd\u6f2b\u56fe\u5e93\u7cbe\u9009 01", "https://img.alicdn.com/imgextra/i3/2210630057461/O1CN01UZOhqX24zCBSH2Yi9_!!2210630057461.jpg"},
            {"\u56fd\u6f2b\u56fe\u5e93\u7cbe\u9009 02", "https://img.alicdn.com/imgextra/i1/2210630057461/O1CN01o58gTm24zCBS1z9jj_!!2210630057461.jpg"},
            {"\u56fd\u6f2b\u56fe\u5e93\u7cbe\u9009 03", "https://img.alicdn.com/imgextra/i4/2210630057461/O1CN01nR8DHs24zCBRu8imW_!!2210630057461.jpg"},
            {"\u56fd\u6f2b\u56fe\u5e93\u7cbe\u9009 04", "https://img.alicdn.com/imgextra/i1/2210630057461/O1CN01QWXRtN24zCBRcFU5z_!!2210630057461.jpg"},
            {"\u56fd\u6f2b\u56fe\u5e93\u7cbe\u9009 05", "https://img.alicdn.com/imgextra/i1/2210630057461/O1CN01Vlmlg524zCBRcCjcg_!!2210630057461.jpg"}
        };
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (int index = 0; index < seeds.length; index++)
        {
            String title = seeds[index][0];
            String imageUrl = seeds[index][1];
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", Long.valueOf(Math.abs((imageUrl + ":" + index).hashCode())));
            item.put("title", title);
            item.put("image_url", imageUrl);
            item.put("download_url", imageUrl);
            item.put("image_urls", normalizeImageUrlList(null, imageUrl));
            item.put("image_count", Integer.valueOf(1));
            item.put("detail_url", MT_WALLPAPER_SOURCE_URL);
            item.put("category_id", Long.valueOf(0L));
            item.put("category_name", "");
            item.put("views", Long.valueOf(0L));
            item.put("fallback_category_ids", Collections.emptyList());
            result.add(item);
        }
        return result;
    }

    private List<Map<String, Object>> buildStaticWallpaperFallbackItems()
    {
        return buildGuomanStaticWallpaperFallbackItems();
    }

    private String wallpaperFallbackTitle(String detailUrl, String fallback)
    {
        String value = StringUtils.defaultString(detailUrl);
        if (value.contains("/5916"))
        {
            return "\u4e8c\u6b21\u5143\u6f2b\u753b\u52a8\u6f2b\u58c1\u7eb8 \u5c71\u7530\u5c0f\u59d0AI\u7ed8\u753b";
        }
        if (value.contains("/5901"))
        {
            return "\u6e38\u620f\u89d2\u8272\u798f\u5229\u7f8e\u56fe \u4e8c\u6b21\u5143\u9b45\u9b54\u7eb9\u58c1\u7eb8";
        }
        if (value.contains("/5900"))
        {
            return "\u9e23\u6f6e \u539f\u795e \u5d29\u574f\u661f\u7a79\u94c1\u9053\u4e8c\u6b21\u5143\u6e38\u620f\u89d2\u8272\u58c1\u7eb8";
        }
        if (value.contains("/5898"))
        {
            return "\u624b\u673a\u58c1\u7eb8 \u4e8c\u6b21\u5143AI\u7ed8\u753b\u552f\u7f8e\u5973\u5b69\u56fe\u96c6";
        }
        if (value.contains("/5893"))
        {
            return "\u624b\u673a\u58c1\u7eb8\u5206\u4eab \u552f\u7f8e\u5973\u5b69\u4e8c\u6b21\u5143\u6e05\u6670\u56fe\u7247";
        }
        if (value.contains("/5882"))
        {
            return "\u738b\u8005\u8363\u8000\u6e38\u620f\u58c1\u7eb8 \u70ed\u95e8\u624b\u6e38\u82f1\u96c4\u76ae\u80a4";
        }
        if (value.contains("/5878"))
        {
            return "\u732b\u7cfb\u5c11\u5973\u53ef\u7231\u5973\u4ec6\u88c5 \u7535\u8111\u684c\u9762\u4e8c\u6b21\u5143\u58c1\u7eb8";
        }
        if (value.contains("/5876"))
        {
            return "\u7535\u8111\u684c\u9762\u58c1\u7eb8 \u552f\u7f8e\u98ce\u683c\u4e8c\u6b21\u5143\u7d2b\u8272\u4e3b\u9898";
        }
        if (value.contains("/5863"))
        {
            return "\u539f\u795e \u9e23\u6f6e \u5d29\u574f\u661f\u7a79\u94c1\u9053\u6e38\u620f\u89d2\u8272\u7f8e\u56fe";
        }
        if (value.contains("/5862"))
        {
            return "\u795e\u91cc\u7eeb\u534e\u5927\u5361\u6e38\u620f\u58c1\u7eb8 \u4e8c\u6b21\u5143\u5973\u5b69\u56fe\u96c6";
        }
        return StringUtils.defaultIfBlank(fallback, "\u6bcf\u65e5\u7f8e\u56fe");
    }

    private List<Long> wallpaperFallbackCategoryIds(String detailUrl)
    {
        String value = StringUtils.defaultString(detailUrl);
        if (value.contains("/5916"))
        {
            return Arrays.asList(Long.valueOf(100003L), Long.valueOf(200029L));
        }
        if (value.contains("/5901"))
        {
            return Arrays.asList(Long.valueOf(100003L), Long.valueOf(200005L));
        }
        if (value.contains("/5900"))
        {
            return Arrays.asList(Long.valueOf(100003L), Long.valueOf(200005L), Long.valueOf(200004L));
        }
        if (value.contains("/5898"))
        {
            return Arrays.asList(Long.valueOf(100002L), Long.valueOf(100003L), Long.valueOf(200029L));
        }
        if (value.contains("/5893"))
        {
            return Arrays.asList(Long.valueOf(100002L), Long.valueOf(100003L));
        }
        if (value.contains("/5882"))
        {
            return Arrays.asList(Long.valueOf(200005L), Long.valueOf(200004L), Long.valueOf(100002L));
        }
        if (value.contains("/5878"))
        {
            return Arrays.asList(Long.valueOf(100001L), Long.valueOf(100003L), Long.valueOf(200029L));
        }
        if (value.contains("/5876"))
        {
            return Arrays.asList(Long.valueOf(100001L), Long.valueOf(100089L), Long.valueOf(200029L));
        }
        if (value.contains("/5863"))
        {
            return Arrays.asList(Long.valueOf(200005L), Long.valueOf(100003L), Long.valueOf(200004L));
        }
        if (value.contains("/5862"))
        {
            return Arrays.asList(Long.valueOf(200005L), Long.valueOf(100003L));
        }
        return Collections.emptyList();
    }

    private List<String> normalizeImageUrlList(Object source, String fallbackImage)
    {
        LinkedHashSet<String> result = new LinkedHashSet<String>();
        if (source instanceof List)
        {
            for (Object entry : (List<?>) source)
            {
                String imageUrl = absoluteMtUrl(StringUtils.trimToEmpty(String.valueOf(entry)));
                if (StringUtils.isNotBlank(imageUrl))
                {
                    result.add(imageUrl);
                }
            }
        }
        if (result.isEmpty() && StringUtils.isNotBlank(fallbackImage))
        {
            result.add(absoluteMtUrl(fallbackImage));
        }
        return new ArrayList<String>(result);
    }

    private int calculateTotalPages(long total, int pageSize)
    {
        if (pageSize <= 0)
        {
            return 1;
        }
        return Math.max(1, (int) Math.ceil((double) total / (double) pageSize));
    }

    private String fetchRemoteText(String address) throws IOException
    {
        HttpURLConnection connection = null;
        try
        {
            URL url = new URL(address);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(6000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8");
            connection.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
            connection.setRequestProperty("Cache-Control", "no-cache");
            connection.setRequestProperty("Pragma", "no-cache");
            connection.setRequestProperty("Upgrade-Insecure-Requests", "1");
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36");
            connection.setRequestProperty("Referer", MT_WALLPAPER_SOURCE_URL);
            int status = connection.getResponseCode();
            InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            if (stream == null)
            {
                throw new IOException("Empty wallpaper response");
            }
            String responseText = new String(StreamUtils.copyToByteArray(stream), StandardCharsets.UTF_8);
            if (status >= 400)
            {
                throw new IOException("Wallpaper response status " + status);
            }
            return responseText;
        }
        finally
        {
            if (connection != null)
            {
                connection.disconnect();
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submitRankMessage(Map<String, Object> payload)
    {
        String title = StringUtils.substring(StringUtils.trimToEmpty(readString(payload, "title", "")), 0, 24);
        String content = StringUtils.substring(StringUtils.trimToEmpty(readString(payload, "content", "")), 0, 120);
        String author = StringUtils.substring(StringUtils.trimToEmpty(readString(payload, "author", "")), 0, 24);
        if (StringUtils.isBlank(title) || StringUtils.isBlank(content))
        {
            throw new ServiceException("\u8bf7\u586b\u5199\u5b8c\u6574\u7684\u7559\u8a00\u5185\u5bb9");
        }

        List<Map<String, Object>> items = getRankMessageItems();
        Map<String, Object> created = new LinkedHashMap<String, Object>();
        created.put("id", nextRankMessageId());
        created.put("title", title);
        created.put("content", content);
        created.put("author", StringUtils.defaultIfBlank(author, "\u8bbf\u5ba2"));
        created.put("reply", "");
        created.put("reply_author", "\u679c\u58f3\u8fd0\u8425");
        created.put("created_at", formatDateTime(new Date(), null));
        created.put("reply_at", "");
        created.put("enabled", Boolean.TRUE);
        items.add(0, created);
        if (items.size() > 120)
        {
            items = new ArrayList<Map<String, Object>>(items.subList(0, 120));
        }
        saveRankMessageItems(items);
        invalidatePublicApiCaches("rankOverview");

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("detail", "\u7559\u8a00\u5df2\u63d0\u4ea4");
        result.put("items", buildRankMessageBoard());
        return result;
    }

    private List<Map<String, Object>> buildRankMessageBoard()
    {
        ensureRankMessageTable();
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> item : getRankMessageItems())
        {
            if (!readBoolean(item, "enabled", true))
            {
                continue;
            }
            result.add(toPublicRankMessage(item));
            if (result.size() >= 8)
            {
                break;
            }
        }
        return result;
    }

    private Map<String, Object> toPublicRankMessage(Map<String, Object> item)
    {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("id", readString(item, "id", ""));
        result.put("title", readString(item, "title", "\u7559\u8a00"));
        result.put("content", readString(item, "content", ""));
        result.put("author", readString(item, "author", "\u8bbf\u5ba2"));
        result.put("time", readString(item, "created_at", ""));
        result.put("reply", readString(item, "reply", ""));
        result.put("reply_author", readString(item, "reply_author", "\u679c\u58f3\u8fd0\u8425"));
        result.put("reply_time", readString(item, "reply_at", ""));
        return result;
    }

    private List<Map<String, Object>> getRankMessageItems()
    {
        ensureRankMessageTable();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select id, title, content, author, reply, reply_author, enabled, "
                + "date_format(created_at, '%Y-%m-%d %H:%i:%s') as created_at, "
                + "date_format(reply_at, '%Y-%m-%d %H:%i:%s') as reply_at "
                + "from " + TABLE_H5_RANK_MESSAGES + " order by created_at desc, id desc");
        if (rows == null || rows.isEmpty())
        {
            List<Map<String, Object>> defaults = buildDefaultRankMessageItems();
            saveRankMessageItems(defaults);
            return defaults;
        }
        return rows.stream()
            .filter(item -> item != null && !item.isEmpty())
            .map(item -> new LinkedHashMap<String, Object>(item))
            .collect(Collectors.toList());
    }

    private List<Map<String, Object>> buildDefaultRankMessageItems()
    {
        List<Map<String, Object>> defaults = new ArrayList<Map<String, Object>>();
        defaults.add(buildDefaultRankMessageItem("rank-default-1", "\u6c42\u5165\u5e93", "\u602a\u7269\u5217\u8f66 2", "\u98ce\u94c3",
            "", "", true, "2026-04-25 09:30:00"));
        defaults.add(buildDefaultRankMessageItem("rank-default-2", "\u60f3\u8981\u66f4\u65b0", "\u5e7b\u517d\u5e15\u9c81\u65b0\u7248\u672c", "\u5317\u5cb8",
            "\u5df2\u52a0\u5165\u5907\u9009\u66f4\u65b0\u5217\u8868", "2026-04-25 11:10:00", true, "2026-04-24 18:20:00"));
        defaults.add(buildDefaultRankMessageItem("rank-default-3", "\u8e72\u4e00\u4e0b", "\u54c8\u8fea\u65af 2 \u6b63\u5f0f\u7248", "\u957f\u8857",
            "", "", true, "2026-04-24 14:45:00"));
        return defaults;
    }

    private Map<String, Object> buildDefaultRankMessageItem(String id, String title, String content, String author,
        String reply, String replyAt, boolean enabled, String createdAt)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", id);
        item.put("title", title);
        item.put("content", content);
        item.put("author", author);
        item.put("reply", reply);
        item.put("reply_author", "\u679c\u58f3\u8fd0\u8425");
        item.put("created_at", createdAt);
        item.put("reply_at", replyAt);
        item.put("enabled", Boolean.valueOf(enabled));
        return item;
    }

    private void saveRankMessageItems(List<Map<String, Object>> items)
    {
        ensureRankMessageTable();
        jdbcTemplate.update("delete from " + TABLE_H5_RANK_MESSAGES);
        List<Map<String, Object>> safeItems = items == null ? Collections.<Map<String, Object>>emptyList() : items;
        for (Map<String, Object> item : safeItems)
        {
            jdbcTemplate.update(
                "insert into " + TABLE_H5_RANK_MESSAGES
                    + " (id, title, content, author, reply, reply_author, enabled, created_at, reply_at, update_by, update_time) "
                    + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                readString(item, "id", nextRankMessageId()),
                readString(item, "title", "\u7559\u8a00"),
                readString(item, "content", ""),
                readString(item, "author", "\u8bbf\u5ba2"),
                readString(item, "reply", ""),
                readString(item, "reply_author", "\u679c\u58f3\u8fd0\u8425"),
                readBoolean(item, "enabled", true),
                toTimestamp(readString(item, "created_at", formatDateTime(new Date(), null))),
                toNullableTimestamp(readString(item, "reply_at", "")),
                "front-api",
                new java.sql.Timestamp(System.currentTimeMillis()));
        }
    }

    private String nextRankMessageId()
    {
        return "rank-" + System.currentTimeMillis();
    }

    private void ensureFrontGameStatTable()
    {
        jdbcTemplate.execute("create table if not exists " + TABLE_FRONT_GAME_STAT + " ("
            + "game_id bigint not null primary key,"
            + "view_count bigint not null default 0,"
            + "transfer_count bigint not null default 0,"
            + "last_view_at datetime null,"
            + "last_transfer_at datetime null,"
            + "create_time datetime null,"
            + "update_time datetime null"
            + ") engine=InnoDB default charset=utf8mb4 collate=utf8mb4_general_ci");
    }

    private void ensureFrontVisitStatTable()
    {
        jdbcTemplate.execute("create table if not exists " + TABLE_FRONT_VISIT_STAT + " ("
            + "visit_id bigint not null auto_increment primary key,"
            + "visitor_id varchar(64) not null,"
            + "page_key varchar(64) not null default 'home',"
            + "route_path varchar(255) default '',"
            + "referrer varchar(500) default '',"
            + "screen_width int default null,"
            + "screen_height int default null,"
            + "ipaddr varchar(64) default '',"
            + "user_agent varchar(255) default '',"
            + "create_time datetime not null,"
            + "key idx_gk_front_visit_time (create_time),"
            + "key idx_gk_front_visit_visitor_time (visitor_id, create_time),"
            + "key idx_gk_front_visit_page_time (page_key, create_time)"
            + ") engine=InnoDB default charset=utf8mb4 collate=utf8mb4_general_ci");
    }

    private void ensureFrontDailyCheckinTable()
    {
        jdbcTemplate.execute("create table if not exists " + TABLE_FRONT_DAILY_CHECKIN + " ("
            + "checkin_id bigint not null auto_increment primary key,"
            + "user_id bigint not null,"
            + "checkin_date date not null,"
            + "points int not null default 10,"
            + "create_time datetime not null,"
            + "unique key uk_gk_front_checkin_user_date (user_id, checkin_date),"
            + "key idx_gk_front_checkin_user_time (user_id, create_time)"
            + ") engine=InnoDB default charset=utf8mb4 collate=utf8mb4_general_ci");
    }

    private Map<String, Object> buildDailyCheckinPayload(Long userId, boolean shouldCheckin)
    {
        if (userId == null)
        {
            throw new ServiceException("Authentication required.");
        }
        ensureFrontDailyCheckinTable();
        if (shouldCheckin)
        {
            jdbcTemplate.update("insert ignore into " + TABLE_FRONT_DAILY_CHECKIN
                + " (user_id, checkin_date, points, create_time) values (?, curdate(), 10, now())", userId);
        }

        long today = safeCountSql("select count(1) from " + TABLE_FRONT_DAILY_CHECKIN
            + " where user_id = " + userId + " and checkin_date = curdate()");
        long totalDays = safeCountSql("select count(1) from " + TABLE_FRONT_DAILY_CHECKIN
            + " where user_id = " + userId);
        long totalPoints = safeCountSql("select coalesce(sum(points), 0) from " + TABLE_FRONT_DAILY_CHECKIN
            + " where user_id = " + userId);
        int streak = calculateCheckinStreak(userId);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("checked_today", today > 0);
        result.put("today_points", today > 0 ? 10 : 0);
        result.put("next_points", 10);
        result.put("continuous_days", streak);
        result.put("total_days", totalDays);
        result.put("total_points", totalPoints);
        result.put("detail", today > 0 ? "今日已签到" : "今日未签到");
        return result;
    }

    private int calculateCheckinStreak(Long userId)
    {
        try
        {
            List<java.sql.Date> dates = jdbcTemplate.queryForList("select checkin_date from " + TABLE_FRONT_DAILY_CHECKIN
                + " where user_id = ? order by checkin_date desc limit 60", java.sql.Date.class, userId);
            if (dates == null || dates.isEmpty())
            {
                return 0;
            }
            java.time.LocalDate cursor = java.time.LocalDate.now();
            int streak = 0;
            for (java.sql.Date date : dates)
            {
                if (date == null)
                {
                    continue;
                }
                java.time.LocalDate value = date.toLocalDate();
                if (value.equals(cursor))
                {
                    streak++;
                    cursor = cursor.minusDays(1);
                    continue;
                }
                if (streak == 0 && value.equals(cursor.minusDays(1)))
                {
                    streak++;
                    cursor = cursor.minusDays(2);
                    continue;
                }
                break;
            }
            return streak;
        }
        catch (Exception ex)
        {
            log.debug("Calculate checkin streak failed", ex);
            return 0;
        }
    }

    private Map<String, Object> buildGameStatPayload(Long gameId)
    {
        ensureFrontGameStatTable();
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        long views = safeCountSql("select coalesce(view_count, 0) from " + TABLE_FRONT_GAME_STAT + " where game_id = " + gameId);
        long transfers = safeCountSql("select coalesce(transfer_count, 0) from " + TABLE_FRONT_GAME_STAT + " where game_id = " + gameId);
        long todayViews = safeCountSql("select count(1) from " + TABLE_FRONT_VISIT_STAT
            + " where page_key = 'detail' and route_path like '%" + gameId + "%' and create_time >= curdate()");
        int trend = (int) Math.max(0L, Math.min(99L, todayViews > 0 ? todayViews * 6L : views % 30L));
        result.put("view_count", views);
        result.put("transfer_count", transfers);
        result.put("trend_percent", trend);
        return result;
    }

    private Map<String, Object> buildSystemRequirementsPayload(GkGame game)
    {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        Map<String, String> scrapedRequirements = parseSpecText(game.getSystemRequirementText());
        Map<String, String> techSpecs = parseSpecText(game.getTechSpecText());
        payload.put("platform", cleanSpecValue(StringUtils.defaultIfBlank(game.getPlatformText(), "Windows"), 24));
        payload.put("storage", cleanStorageSpecValue(firstNonBlankMapValue(scrapedRequirements, techSpecs,
            "\u5b58\u50a8\u7a7a\u95f4", "\u786c\u76d8", "\u5927\u5c0f", StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "\u5f85\u8865\u5145")),
            StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "\u5f85\u8865\u5145")));
        payload.put("language", cleanSpecValue(firstNonBlankMapValue(scrapedRequirements, techSpecs, "\u8bed\u8a00", "\u652f\u6301\u8bed\u8a00", StringUtils.defaultIfBlank(game.getLanguageText(), "\u5f85\u8865\u5145")), 30));
        payload.put("processor", cleanSpecValue(firstNonBlankMapValue(scrapedRequirements, techSpecs, "\u5904\u7406\u5668", "cpu", "\u5f85\u8865\u5145"), 42));
        payload.put("memory", cleanSpecValue(firstNonBlankMapValue(scrapedRequirements, techSpecs, "\u5185\u5b58", "ram", "\u5f85\u8865\u5145"), 28));
        payload.put("graphics", cleanSpecValue(firstNonBlankMapValue(scrapedRequirements, techSpecs, "\u663e\u5361", "gpu", "\u56fe\u5f62", "\u5f85\u8865\u5145"), 42));
        payload.put("network", cleanSpecValue(firstNonBlankMapValue(scrapedRequirements, techSpecs, "\u7f51\u7edc", StringUtils.isNotBlank(game.getPrimaryDownloadUrl()) ? "\u9700\u8981\u7f51\u7edc\u4e0b\u8f7d\u8d44\u6e90" : "\u5f85\u8865\u5145"), 30));
        payload.put("raw", StringUtils.defaultString(game.getSystemRequirementText()));
        payload.put("tech_specs", StringUtils.defaultString(game.getTechSpecText()));
        return payload;
    }

    private String cleanStorageSpecValue(String value, String fallback)
    {
        String normalized = StringUtils.trimToEmpty(value);
        Matcher matcher = Pattern.compile("(?i)(\\d+(?:\\.\\d+)?)\\s*(TB|GB|MB|KB|GiB|MiB)").matcher(normalized);
        if (matcher.find())
        {
            String unit = matcher.group(2).toUpperCase(Locale.ROOT);
            if ("GIB".equals(unit))
            {
                unit = "GB";
            }
            else if ("MIB".equals(unit))
            {
                unit = "MB";
            }
            return matcher.group(1) + unit;
        }
        return cleanSpecValue(StringUtils.defaultIfBlank(fallback, value), 18);
    }

    private String cleanSpecValue(String value, int maxLength)
    {
        String normalized = StringUtils.trimToEmpty(value)
            .replaceAll("[\\r\\n\\t]+", " ")
            .replaceAll("\\s+", " ");
        int pipeIndex = normalized.indexOf('|');
        if (pipeIndex > 0)
        {
            normalized = normalized.substring(0, pipeIndex).trim();
        }
        if (StringUtils.isBlank(normalized))
        {
            return "\u5f85\u8865\u5145";
        }
        if (maxLength > 0 && normalized.length() > maxLength)
        {
            return normalized.substring(0, maxLength) + "...";
        }
        return normalized;
    }

    private Map<String, String> parseSpecText(String text)
    {
        Map<String, String> result = new LinkedHashMap<String, String>();
        if (StringUtils.isBlank(text))
        {
            return result;
        }
        for (String line : text.split("\\r?\\n"))
        {
            String normalized = StringUtils.trimToEmpty(line);
            if (StringUtils.isBlank(normalized))
            {
                continue;
            }
            String[] parts = normalized.split("[:\uff1a]", 2);
            if (parts.length == 2 && StringUtils.isNotBlank(parts[0]) && StringUtils.isNotBlank(parts[1]))
            {
                result.put(parts[0].trim().toLowerCase(Locale.ROOT), parts[1].trim());
            }
        }
        return result;
    }

    private String firstNonBlankMapValue(Map<String, String> primary, Map<String, String> secondary, String... keysAndFallback)
    {
        if (keysAndFallback == null || keysAndFallback.length == 0)
        {
            return "";
        }
        String fallback = keysAndFallback[keysAndFallback.length - 1];
        for (int i = 0; i < keysAndFallback.length - 1; i++)
        {
            String key = StringUtils.defaultString(keysAndFallback[i]).toLowerCase(Locale.ROOT);
            String value = lookupSpecValue(primary, key);
            if (StringUtils.isNotBlank(value))
            {
                return value;
            }
            value = lookupSpecValue(secondary, key);
            if (StringUtils.isNotBlank(value))
            {
                return value;
            }
        }
        return fallback;
    }

    private String lookupSpecValue(Map<String, String> specs, String keyword)
    {
        if (specs == null || specs.isEmpty() || StringUtils.isBlank(keyword))
        {
            return null;
        }
        for (Map.Entry<String, String> entry : specs.entrySet())
        {
            if (StringUtils.defaultString(entry.getKey()).contains(keyword))
            {
                return entry.getValue();
            }
        }
        return null;
    }
    private Map<String, Object> buildHomeTopStatsPayload(List<GkGame> games)
    {
        Map<String, Object> stats = new LinkedHashMap<String, Object>();
        long publishedCount = games == null ? safeCountSql("select count(1) from gk_game where publish_status = 'published'")
            : games.size();
        long versionCount = safeCountSql("select count(1) from gk_game_version gv inner join gk_game g on g.game_id = gv.game_id where g.publish_status = 'published'");
        long todayUpdates = safeCountSql("select count(distinct g.game_id) from gk_game g left join gk_game_version gv on gv.game_id = g.game_id "
            + "where g.publish_status = 'published' and greatest(coalesce(g.update_time, g.create_time), coalesce(gv.update_time, gv.create_time), coalesce(g.create_time, gv.create_time)) >= curdate()");
        long weekUpdates = safeCountSql("select count(distinct g.game_id) from gk_game g left join gk_game_version gv on gv.game_id = g.game_id "
            + "where g.publish_status = 'published' and greatest(coalesce(g.update_time, g.create_time), coalesce(gv.update_time, gv.create_time), coalesce(g.create_time, gv.create_time)) >= date_sub(curdate(), interval weekday(curdate()) day)");
        stats.put("updated_game_count", publishedCount);
        stats.put("game_version_count", versionCount);
        stats.put("today_update_count", todayUpdates);
        stats.put("week_update_count", weekUpdates);
        return stats;
    }

    private Map<String, Object> buildHomeSiteStatsPayload()
    {
        try
        {
            ensureFrontVisitStatTable();
        }
        catch (Exception ex)
        {
            log.debug("Ensure front visit table failed for site stats", ex);
        }
        Map<String, Object> stats = new LinkedHashMap<String, Object>();
        long onlineCount = safeCountSql("select count(distinct visitor_id) from " + TABLE_FRONT_VISIT_STAT
            + " where create_time >= date_sub(now(), interval 10 minute)");
        long todayViewCount = safeCountSql("select count(1) from " + TABLE_FRONT_VISIT_STAT + " where create_time >= curdate()");
        long registeredUsers = Math.max(
            safeCountSql("select count(1) from gk_user_profile"),
            safeCountSql("select count(1) from sys_user where del_flag = '0' and user_id <> 1"));
        long distinctVisitors = safeCountSql("select count(distinct visitor_id) from " + TABLE_FRONT_VISIT_STAT);
        stats.put("online_count", onlineCount);
        stats.put("today_view_count", todayViewCount);
        stats.put("cumulative_user_count", Math.max(registeredUsers, distinctVisitors));
        return stats;
    }

    private long safeCountSql(String sql)
    {
        try
        {
            Long value = jdbcTemplate.queryForObject(sql, Long.class);
            return value == null ? 0L : value.longValue();
        }
        catch (Exception ex)
        {
            log.debug("Count sql failed: {}", sql, ex);
            return 0L;
        }
    }

    private String buildVisitorId(String ipaddr, String userAgent)
    {
        String seed = StringUtils.defaultString(ipaddr) + "|" + StringUtils.defaultString(userAgent);
        return "anon-" + Integer.toHexString(seed.hashCode());
    }

    private Integer clampInteger(Integer value, int min, int max)
    {
        if (value == null)
        {
            return null;
        }
        return Math.max(min, Math.min(max, value.intValue()));
    }

    private void recordGameView(Long gameId)
    {
        incrementGameStat(gameId, "view_count", "last_view_at");
    }

    private void incrementGameStat(Long gameId, String countColumn, String timeColumn)
    {
        if (gameId == null)
        {
            return;
        }
        if (!"view_count".equals(countColumn) && !"transfer_count".equals(countColumn))
        {
            return;
        }
        if (!"last_view_at".equals(timeColumn) && !"last_transfer_at".equals(timeColumn))
        {
            return;
        }
        try
        {
            ensureFrontGameStatTable();
            String viewValue = "view_count".equals(countColumn) ? "1" : "0";
            String transferValue = "transfer_count".equals(countColumn) ? "1" : "0";
            String lastViewValue = "last_view_at".equals(timeColumn) ? "now()" : "null";
            String lastTransferValue = "last_transfer_at".equals(timeColumn) ? "now()" : "null";
            jdbcTemplate.update("insert into " + TABLE_FRONT_GAME_STAT
                + " (game_id, view_count, transfer_count, last_view_at, last_transfer_at, create_time, update_time)"
                + " values (?, " + viewValue + ", " + transferValue + ", " + lastViewValue + ", " + lastTransferValue + ", now(), now())"
                + " on duplicate key update " + countColumn + " = " + countColumn + " + 1,"
                + " " + timeColumn + " = now(), update_time = now()", gameId);
            invalidatePublicApiCaches("rankOverview", "homeFeed");
        }
        catch (Exception ex)
        {
            log.debug("Record front game stat failed: gameId={}, countColumn={}", gameId, countColumn, ex);
        }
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

    private java.sql.Timestamp toTimestamp(String value)
    {
        try
        {
            return java.sql.Timestamp.valueOf(StringUtils.defaultIfBlank(value, formatDateTime(new Date(), null)));
        }
        catch (Exception ex)
        {
            return new java.sql.Timestamp(System.currentTimeMillis());
        }
    }

    private java.sql.Timestamp toNullableTimestamp(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return null;
        }
        return toTimestamp(value);
    }

    private Map<String, Object> buildBootSplashConfig()
    {
        Map<String, Object> splash = new LinkedHashMap<String, Object>();
        GkRemoteSplash remoteSplash = remoteSplashService.selectActiveRemoteSplash();
        String imageUrl = remoteSplash == null
            ? StringUtils.defaultIfBlank(sysConfigService.selectConfigByKey(CONFIG_BOOT_SPLASH_IMAGE), DEFAULT_BOOT_SPLASH_IMAGE)
            : StringUtils.defaultIfBlank(remoteSplash.getImageUrl(), DEFAULT_BOOT_SPLASH_IMAGE);
        String targetUrl = remoteSplash == null
            ? StringUtils.trimToEmpty(sysConfigService.selectConfigByKey(CONFIG_BOOT_SPLASH_LINK))
            : StringUtils.trimToEmpty(remoteSplash.getTargetUrl());
        imageUrl = normalizeBootSplashImageUrl(imageUrl);
        if (StringUtils.isBlank(targetUrl) && DEFAULT_BOOT_SPLASH_IMAGE.equals(imageUrl))
        {
            targetUrl = BAOZANGTUKU_PHONE_SOURCE_URL;
        }
        splash.put("title", remoteSplash == null ? "" : normalizeRemoteText(remoteSplash.getSplashTitle()));
        splash.put("image_url", imageUrl);
        splash.put("target_url", targetUrl);
        splash.put("clickable", StringUtils.isNotBlank(targetUrl));
        splash.put("cycle_type", remoteSplash == null ? "permanent" : StringUtils.defaultIfBlank(remoteSplash.getCycleType(), "permanent"));
        return splash;
    }

    private String normalizeBootSplashImageUrl(String imageUrl)
    {
        String value = StringUtils.trimToEmpty(imageUrl);
        if (StringUtils.isBlank(value)
            || LEGACY_BOOT_SPLASH_IMAGE.equalsIgnoreCase(value)
            || BAOZANGTUKU_PHONE_SOURCE_URL.equalsIgnoreCase(value))
        {
            return DEFAULT_BOOT_SPLASH_IMAGE;
        }
        String localUploadPath = toLocalUploadPath(value);
        if (StringUtils.isNotBlank(localUploadPath))
        {
            return localUploadPath;
        }
        return value;
    }

    private String toLocalUploadPath(String imageUrl)
    {
        try
        {
            URL url = new URL(imageUrl);
            String host = StringUtils.defaultString(url.getHost()).toLowerCase(Locale.ROOT);
            if (!("localhost".equals(host) || "127.0.0.1".equals(host) || "0.0.0.0".equals(host) || "::1".equals(host)))
            {
                return "";
            }
            String file = StringUtils.defaultString(url.getFile());
            return file.startsWith("/profile/upload/") ? file : "";
        }
        catch (MalformedURLException ex)
        {
            return "";
        }
    }

    private Map<String, Object> buildRemoteNoticeConfig()
    {
        GkRemoteNotice notice = remoteNoticeService.selectActiveRemoteNotice();
        if (notice == null)
        {
            return null;
        }
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("id", notice.getRemoteNoticeId());
        payload.put("title", normalizeRemoteText(notice.getNoticeTitle()));
        payload.put("summary", normalizeRemoteText(notice.getNoticeSummary()));
        payload.put("image_url", normalizePublicMediaUrl(notice.getImageUrl()));
        payload.put("button_text", StringUtils.defaultIfBlank(notice.getButtonText(), "立即查看"));
        payload.put("target_url", StringUtils.defaultString(notice.getTargetUrl()));
        payload.put("frequency_mode", StringUtils.defaultIfBlank(notice.getFrequencyMode(), "once"));
        payload.put("clickable", StringUtils.isNotBlank(notice.getTargetUrl()));
        return payload;
    }

    private List<GkClientVersion> selectDownloadHubVersions()
    {
        GkClientVersion query = new GkClientVersion();
        query.setStatus("0");
        List<GkClientVersion> versions = gkClientVersionMapper.selectClientVersionList(query);
        return versions.stream()
            .filter(item -> "0".equals(StringUtils.defaultIfBlank(item.getStatus(), "0")))
            .filter(item -> !"1".equals(StringUtils.defaultIfBlank(item.getShowInDownloadHub(), "0")))
            .sorted((left, right) -> {
                int leftSort = left.getSortOrder() == null ? 999 : left.getSortOrder().intValue();
                int rightSort = right.getSortOrder() == null ? 999 : right.getSortOrder().intValue();
                if (leftSort != rightSort)
                {
                    return Integer.compare(leftSort, rightSort);
                }
                int currentCompare = Boolean.compare(!"0".equals(left.getIsCurrent()), !"0".equals(right.getIsCurrent()));
                if (currentCompare != 0)
                {
                    return currentCompare;
                }
                return Long.compare(
                    right.getClientVersionId() == null ? 0L : right.getClientVersionId().longValue(),
                    left.getClientVersionId() == null ? 0L : left.getClientVersionId().longValue());
            })
            .collect(Collectors.toList());
    }

    private Map<String, Object> toDownloadHubCard(GkClientVersion version)
    {
        Map<String, Object> item = toClientRelease(version);
        item.put("display_name", StringUtils.defaultIfBlank(version.getDisplayName(), version.getVersionName()));
        item.put("short_label", StringUtils.defaultIfBlank(version.getShortLabel(), buildDownloadHubShortLabel(version)));
        item.put("platform", StringUtils.defaultString(version.getPlatform()));
        item.put("platform_label", buildDownloadHubPlatformLabel(version.getPlatform()));
        item.put("channel", StringUtils.defaultString(version.getChannel()));
        item.put("icon_url", normalizePublicMediaUrl(version.getIconUrl()));
        item.put("hero_image_url", normalizePublicMediaUrl(StringUtils.defaultIfBlank(version.getHeroImageUrl(), version.getIntroImageUrl())));
        item.put("intro_image_url", normalizePublicMediaUrl(StringUtils.defaultIfBlank(version.getIntroImageUrl(), version.getHeroImageUrl())));
        item.put("summary_text", StringUtils.defaultIfBlank(version.getSummaryText(), StringUtils.defaultString(version.getReleaseNotes())));
        item.put("cta_text", StringUtils.defaultIfBlank(version.getCtaText(), "立即下载"));
        item.put("is_current", "0".equals(version.getIsCurrent()));
        item.put("sort_order", version.getSortOrder() == null ? 999 : version.getSortOrder());
        return item;
    }

    private Map<String, Object> getCachedPublicPayload(String key, Supplier<Map<String, Object>> loader)
    {
        TimedValue<Map<String, Object>> cached = publicApiCache.get(key);
        if (cached != null && cached.isFresh(PUBLIC_API_CACHE_TTL_MS))
        {
            return cached.value;
        }
        synchronized (publicApiCache)
        {
            cached = publicApiCache.get(key);
            if (cached != null && cached.isFresh(PUBLIC_API_CACHE_TTL_MS))
            {
                return cached.value;
            }
            Map<String, Object> payload = loader.get();
            publicApiCache.put(key, new TimedValue<Map<String, Object>>(payload));
            return payload;
        }
    }

    private void invalidatePublicApiCaches(String... keys)
    {
        if (keys == null || keys.length == 0)
        {
            publicApiCache.clear();
            return;
        }
        for (String key : keys)
        {
            publicApiCache.remove(key);
        }
    }

    private void refreshCategoryCaches()
    {
        activeCategoriesCache = null;
        homeCategoriesCache = null;
        searchCategoriesCache = null;
    }

    private List<GkGame> refreshPublishedGamesCache()
    {
        enforceTouchGalGalgameCategory(queryCategoryIdByName("Galgame"));
        GkGame query = new GkGame();
        query.setPublishStatus("published");
        List<GkGame> games = gkGameMapper.selectGameList(query);
        List<GkGame> safeGames = games == null ? Collections.<GkGame>emptyList() : games;
        publishedGamesCache = new TimedValue<List<GkGame>>(safeGames);
        return safeGames;
    }

    private Map<Long, List<GkGame>> refreshGamesByCategoryCache()
    {
        List<GkGame> games = getPublishedGames();
        Map<Long, GkGame> gameMap = new LinkedHashMap<Long, GkGame>();
        Map<Long, LinkedHashSet<Long>> categoryIdsByGame = new LinkedHashMap<Long, LinkedHashSet<Long>>();
        for (GkGame game : games)
        {
            if (game != null && game.getGameId() != null)
            {
                gameMap.put(game.getGameId(), game);
                if (game.getPrimaryCategoryId() != null)
                {
                    categoryIdsByGame.computeIfAbsent(game.getGameId(), key -> new LinkedHashSet<Long>())
                        .add(game.getPrimaryCategoryId());
                }
            }
        }

        Map<Long, LinkedHashMap<Long, GkGame>> bucketMap = new LinkedHashMap<Long, LinkedHashMap<Long, GkGame>>();
        for (GkGame game : games)
        {
            if (game == null || game.getGameId() == null || game.getPrimaryCategoryId() == null)
            {
                continue;
            }
            bucketMap.computeIfAbsent(game.getPrimaryCategoryId(), key -> new LinkedHashMap<Long, GkGame>())
                .put(game.getGameId(), game);
        }

        List<Map<String, Object>> relations = jdbcTemplate.queryForList(
            "select category_id, game_id from gk_game_category_rel order by category_id asc, game_id asc");
        for (Map<String, Object> relation : relations)
        {
            Long categoryId = toLong(relation.get("category_id"));
            Long gameId = toLong(relation.get("game_id"));
            GkGame game = gameMap.get(gameId);
            if (categoryId == null || game == null)
            {
                continue;
            }
            bucketMap.computeIfAbsent(categoryId, key -> new LinkedHashMap<Long, GkGame>())
                .put(gameId, game);
            categoryIdsByGame.computeIfAbsent(gameId, key -> new LinkedHashSet<Long>()).add(categoryId);
        }

        Map<Long, List<GkGame>> result = new LinkedHashMap<Long, List<GkGame>>();
        for (Map.Entry<Long, LinkedHashMap<Long, GkGame>> entry : bucketMap.entrySet())
        {
            result.put(entry.getKey(), new ArrayList<GkGame>(entry.getValue().values()));
        }
        Map<Long, List<Long>> gameCategories = new LinkedHashMap<Long, List<Long>>();
        for (Map.Entry<Long, LinkedHashSet<Long>> entry : categoryIdsByGame.entrySet())
        {
            gameCategories.put(entry.getKey(), new ArrayList<Long>(entry.getValue()));
        }
        gamesByCategoryCache = new TimedValue<Map<Long, List<GkGame>>>(result);
        categoryIdsByGameCache = new TimedValue<Map<Long, List<Long>>>(gameCategories);
        return result;
    }

    private List<Long> getCategoryIdsByGameId(Long gameId)
    {
        if (gameId == null)
        {
            return Collections.emptyList();
        }
        TimedValue<Map<Long, List<Long>>> cached = categoryIdsByGameCache;
        Map<Long, List<Long>> categoryMap;
        if (cached != null && cached.isFresh(LOOKUP_CACHE_TTL_MS))
        {
            categoryMap = cached.value;
        }
        else
        {
            synchronized (this)
            {
                cached = categoryIdsByGameCache;
                if (cached != null && cached.isFresh(LOOKUP_CACHE_TTL_MS))
                {
                    categoryMap = cached.value;
                }
                else
                {
                    refreshGamesByCategoryCache();
                    categoryMap = categoryIdsByGameCache == null ? Collections.<Long, List<Long>>emptyMap() : categoryIdsByGameCache.value;
                }
            }
        }
        List<Long> ids = categoryMap.get(gameId);
        return ids == null ? Collections.<Long>emptyList() : ids;
    }

    private Long toLong(Object value)
    {
        if (value instanceof Number)
        {
            return ((Number) value).longValue();
        }
        if (value == null)
        {
            return null;
        }
        String textValue = StringUtils.trimToEmpty(String.valueOf(value));
        if (StringUtils.isBlank(textValue))
        {
            return null;
        }
        try
        {
            return Long.valueOf(textValue);
        }
        catch (NumberFormatException ignored)
        {
            return null;
        }
    }

    private Integer toInteger(Object value)
    {
        Long longValue = toLong(value);
        return longValue == null ? null : Integer.valueOf(longValue.intValue());
    }

    private List<GkGame> getPublishedGames()
    {
        TimedValue<List<GkGame>> cached = publishedGamesCache;
        if (cached != null && cached.isFresh(LOOKUP_CACHE_TTL_MS))
        {
            return cached.value;
        }
        synchronized (this)
        {
            cached = publishedGamesCache;
            if (cached != null && cached.isFresh(LOOKUP_CACHE_TTL_MS))
            {
                return cached.value;
            }
            return refreshPublishedGamesCache();
        }
    }

    private List<GkCategory> getHomeCategories()
    {
        TimedValue<List<GkCategory>> cached = homeCategoriesCache;
        if (cached != null && cached.isFresh(LOOKUP_CACHE_TTL_MS))
        {
            return cached.value;
        }
        GkCategory query = new GkCategory();
        query.setShowInHome("0");
        query.setStatus("0");
        List<GkCategory> categories = gkCategoryMapper.selectCategoryList(query);
        if (categories == null || categories.isEmpty())
        {
            return Collections.<GkCategory>emptyList();
        }
        List<GkCategory> visibleCategories = categories.stream()
            .filter(category -> !selectDisplayGamesByCategory(category.getCategoryId(), 1).isEmpty())
            .collect(Collectors.toList());
        List<GkCategory> result = visibleCategories.isEmpty() ? categories : visibleCategories;
        homeCategoriesCache = new TimedValue<List<GkCategory>>(result);
        return result;
    }

    private List<GkCategory> getSearchCategories()
    {
        TimedValue<List<GkCategory>> cached = searchCategoriesCache;
        if (cached != null && cached.isFresh(LOOKUP_CACHE_TTL_MS))
        {
            return cached.value;
        }
        GkCategory query = new GkCategory();
        query.setShowInSearch("0");
        query.setStatus("0");
        List<GkCategory> categories = gkCategoryMapper.selectCategoryList(query);
        List<GkCategory> result = categories == null ? Collections.<GkCategory>emptyList() : categories;
        searchCategoriesCache = new TimedValue<List<GkCategory>>(result);
        return result;
    }

    private List<GkCategory> getRankCategories()
    {
        List<GkCategory> categories = getActiveCategories();
        List<GkCategory> visibleCategories = categories.stream()
            .filter(category -> !selectDisplayGamesByCategory(category.getCategoryId(), 1).isEmpty())
            .collect(Collectors.toList());
        return visibleCategories.isEmpty() ? categories : visibleCategories;
    }

    private List<GkCategory> getActiveCategories()
    {
        TimedValue<List<GkCategory>> cached = activeCategoriesCache;
        if (cached != null && cached.isFresh(LOOKUP_CACHE_TTL_MS))
        {
            return cached.value;
        }
        GkCategory query = new GkCategory();
        query.setStatus("0");
        List<GkCategory> categories = gkCategoryMapper.selectCategoryList(query);
        List<GkCategory> result = categories == null ? Collections.<GkCategory>emptyList() : categories;
        activeCategoriesCache = new TimedValue<List<GkCategory>>(result);
        return result;
    }

    private List<GkRankingBoard> getActiveBoards()
    {
        GkRankingBoard query = new GkRankingBoard();
        query.setStatus("0");
        List<GkRankingBoard> boards = gkRankingBoardService.selectRankingBoardList(query);
        return boards == null ? Collections.<GkRankingBoard>emptyList() : boards;
    }

    private List<Map<String, Object>> buildOverviewBoardPayloads(List<GkRankingBoard> boards)
    {
        List<Map<String, Object>> payloads = new ArrayList<Map<String, Object>>();
        for (Map<String, String> config : buildStableOverviewBoardConfigs())
        {
            String boardType = config.get("boardType");
            String boardName = config.get("boardName");
            GkRankingBoard board = findBoardForOverview(boards, boardType, boardName);

            List<GkGame> boardGames = selectMetricRankGames(boardType, 12);
            if (boardGames.isEmpty())
            {
                boardGames = buildMixedCategoryGames(getRankCategories(), 4, 16);
            }
            if (boardGames.isEmpty())
            {
                continue;
            }

            List<GkGame> podiumSource = boardGames.stream().limit(3).collect(Collectors.toList());
            List<Map<String, Object>> podium = new ArrayList<Map<String, Object>>();
            for (int i = 0; i < Math.min(3, podiumSource.size()); i++)
            {
                podium.add(toPodiumDisplayCard(podiumSource.get(i), i + 1));
            }

            List<Map<String, Object>> rankList = new ArrayList<Map<String, Object>>();
            for (int i = 0; i < boardGames.size(); i++)
            {
                rankList.add(toRankListDisplayCard(boardGames.get(i), i + 1));
            }

            List<Map<String, Object>> upcoming = board == null ? Collections.<Map<String, Object>>emptyList() : getUpcomingPreviewCards(board, 4);
            if (upcoming.isEmpty())
            {
                upcoming = buildFallbackUpcomingCards(4);
            }

            Map<String, Object> payload = new LinkedHashMap<String, Object>();
            payload.put("name", boardName);
            payload.put("board_type", boardType);
            payload.put("podium_cards", podium);
            payload.put("rank_list", rankList);
            payload.put("upcoming_cards", upcoming);
            payloads.add(payload);
        }
        return payloads;
    }

    private List<Map<String, String>> buildStableOverviewBoardConfigs()
    {
        List<Map<String, String>> configs = new ArrayList<Map<String, String>>();
        configs.add(buildOverviewBoardConfig("\u70ed\u5ea6\u4e0a\u5347", "heat_rising"));
        configs.add(buildOverviewBoardConfig("\u4e0b\u8f7d\u6700\u9ad8", "top_downloads"));
        configs.add(buildOverviewBoardConfig("\u53e3\u7891\u5dc5\u5cf0", "top_rated"));
        return configs;
    }

    private List<Map<String, String>> buildOverviewBoardConfigs()
    {
        List<Map<String, String>> configs = new ArrayList<Map<String, String>>();
        configs.add(buildOverviewBoardConfig("热度上升", "heat_rising"));
        configs.add(buildOverviewBoardConfig("下载最高", "top_downloads"));
        configs.add(buildOverviewBoardConfig("口碑巅峰", "top_rated"));
        return configs;
    }

    private Map<String, String> buildOverviewBoardConfig(String boardName, String boardType)
    {
        Map<String, String> config = new LinkedHashMap<String, String>();
        config.put("boardName", boardName);
        config.put("boardType", boardType);
        return config;
    }

    private GkRankingBoard findBoardForOverview(List<GkRankingBoard> boards, String boardType, String boardName)
    {
        if (boards == null || boards.isEmpty())
        {
            return null;
        }
        for (GkRankingBoard board : boards)
        {
            if (StringUtils.equalsIgnoreCase(StringUtils.defaultString(board.getBoardType()), boardType))
            {
                return board;
            }
        }
        for (GkRankingBoard board : boards)
        {
            if (StringUtils.equals(StringUtils.defaultString(board.getBoardName()), boardName))
            {
                return board;
            }
        }
        return boards.get(0);
    }

    private List<GkGame> buildBoardGameCards(String boardType, int limit)
    {
        return selectOverallBoardGames(boardType, limit);
    }

    private List<GkGame> getBoardGames(Long boardId, int limit)
    {
        GkRankingEntry query = new GkRankingEntry();
        query.setBoardId(boardId);
        query.setStatus("0");
        List<GkRankingEntry> entries = gkRankingEntryMapper.selectRankingEntryList(query);
        List<GkGame> games = new ArrayList<GkGame>();
        for (GkRankingEntry entry : entries)
        {
            GkGame game = gkGameMapper.selectGameById(entry.getGameId());
            if (game != null && isPublished(game))
            {
                games.add(game);
            }
            if (games.size() >= limit)
            {
                break;
            }
        }
        return games;
    }

    private List<GkGame> buildMixedCategoryGames(List<GkCategory> categories, int perCategory, int totalLimit)
    {
        LinkedHashMap<Long, GkGame> collected = new LinkedHashMap<Long, GkGame>();
        for (GkCategory category : categories)
        {
            List<GkGame> categoryGames = selectTopGamesByCategory(category.getCategoryId(), perCategory, "hot_list");
            for (GkGame game : categoryGames)
            {
                if (game != null && !collected.containsKey(game.getGameId()))
                {
                    collected.put(game.getGameId(), game);
                }
                if (collected.size() >= totalLimit)
                {
                    return new ArrayList<GkGame>(collected.values());
                }
            }
        }
        return new ArrayList<GkGame>(collected.values());
    }

    private List<GkGame> selectPublishedGamesByCategory(Long categoryId, int limit)
    {
        if (categoryId == null)
        {
            return Collections.emptyList();
        }
        TimedValue<Map<Long, List<GkGame>>> cached = gamesByCategoryCache;
        Map<Long, List<GkGame>> categoryMap;
        if (cached != null && cached.isFresh(LOOKUP_CACHE_TTL_MS))
        {
            categoryMap = cached.value;
        }
        else
        {
            synchronized (this)
            {
                cached = gamesByCategoryCache;
                if (cached != null && cached.isFresh(LOOKUP_CACHE_TTL_MS))
                {
                    categoryMap = cached.value;
                }
                else
                {
                    categoryMap = refreshGamesByCategoryCache();
                }
            }
        }
        List<GkGame> games = categoryMap.get(categoryId);
        if (games == null || games.isEmpty())
        {
            return Collections.emptyList();
        }
        if (limit <= 0 || games.size() <= limit)
        {
            return new ArrayList<GkGame>(games);
        }
        return new ArrayList<GkGame>(games.subList(0, limit));
    }

    private List<GkGame> selectTopGamesByCategory(Long categoryId, int limit, String boardType)
    {
        List<GkGame> games = selectDisplayGamesByCategory(categoryId, 64);
        if (games.isEmpty())
        {
            return Collections.emptyList();
        }
        return games.stream()
            .sorted((left, right) -> Double.compare(scoreGameForBoard(right, boardType), scoreGameForBoard(left, boardType)))
            .limit(limit)
            .collect(Collectors.toList());
    }

    private List<GkGame> selectTopGamesByCategoryMetric(Long categoryId, int limit, String boardType, Map<Long, Long> metrics)
    {
        List<GkGame> games = selectDisplayGamesByCategory(categoryId, 64);
        if (games.isEmpty())
        {
            return Collections.emptyList();
        }
        games.sort((left, right) -> compareGamesForMetricRank(left, right, boardType, metrics));
        return games.stream().limit(limit).collect(Collectors.toList());
    }

    private List<Map<String, Object>> buildSustainedHeatRankList()
    {
        List<GkGame> games = selectMetricRankGames("heat_rising", 12);
        List<Map<String, Object>> rankList = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < games.size(); i++)
        {
            rankList.add(toRankListDisplayCard(games.get(i), i + 1));
        }
        return rankList;
    }

    private List<GkGame> selectMetricRankGames(String boardType, int limit)
    {
        if (limit <= 0)
        {
            return Collections.emptyList();
        }
        Map<Long, Long> metrics = loadRankMetricCounts(boardType);
        List<GkGame> games = new ArrayList<GkGame>(getPublishedGames());
        games.sort((left, right) -> compareGamesForMetricRank(left, right, boardType, metrics));
        return games.stream().limit(limit).collect(Collectors.toList());
    }

    private int compareGamesForMetricRank(GkGame left, GkGame right, String boardType, Map<Long, Long> metrics)
    {
        long leftMetric = getRankMetric(left, metrics);
        long rightMetric = getRankMetric(right, metrics);
        int metricCompare = Long.compare(rightMetric, leftMetric);
        if (metricCompare != 0)
        {
            return metricCompare;
        }
        int scoreCompare = Double.compare(scoreGameForBoard(right, boardType), scoreGameForBoard(left, boardType));
        if (scoreCompare != 0)
        {
            return scoreCompare;
        }
        long leftId = left == null || left.getGameId() == null ? 0L : left.getGameId().longValue();
        long rightId = right == null || right.getGameId() == null ? 0L : right.getGameId().longValue();
        return Long.compare(rightId, leftId);
    }

    private long getRankMetric(GkGame game, Map<Long, Long> metrics)
    {
        if (game == null || game.getGameId() == null || metrics == null)
        {
            return 0L;
        }
        Long value = metrics.get(game.getGameId());
        return value == null ? 0L : value.longValue();
    }

    private Map<Long, Long> loadRankMetricCounts(String boardType)
    {
        if (isDownloadRankBoard(boardType))
        {
            return loadTransferMetricCounts();
        }
        if (isReputationRankBoard(boardType))
        {
            return loadFavoriteMetricCounts();
        }
        return loadFrontGameStatMetricCounts("view_count");
    }

    private boolean isDownloadRankBoard(String boardType)
    {
        String type = StringUtils.defaultString(boardType).toLowerCase(Locale.ROOT);
        return type.contains("download") || type.contains("transfer");
    }

    private boolean isReputationRankBoard(String boardType)
    {
        String type = StringUtils.defaultString(boardType).toLowerCase(Locale.ROOT);
        return type.contains("rated") || type.contains("reputation") || type.contains("favorite");
    }

    private Map<Long, Long> loadFrontGameStatMetricCounts(String columnName)
    {
        ensureFrontGameStatTable();
        Map<Long, Long> metrics = new HashMap<Long, Long>();
        try
        {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select game_id, " + columnName + " as metric from " + TABLE_FRONT_GAME_STAT + " where " + columnName + " > 0");
            fillMetricMap(metrics, rows);
        }
        catch (Exception ex)
        {
            log.debug("Load front game stat metric failed: {}", columnName, ex);
        }
        return metrics;
    }

    private Map<Long, Long> loadTransferMetricCounts()
    {
        ensureFrontGameStatTable();
        Map<Long, Long> metrics = new HashMap<Long, Long>();
        try
        {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select g.game_id, greatest(coalesce(s.transfer_count, 0), coalesce(l.transfer_count, 0)) as metric "
                    + "from gk_game g "
                    + "left join " + TABLE_FRONT_GAME_STAT + " s on s.game_id = g.game_id "
                    + "left join (select game_id, count(1) as transfer_count from gk_user_library group by game_id) l on l.game_id = g.game_id "
                    + "where greatest(coalesce(s.transfer_count, 0), coalesce(l.transfer_count, 0)) > 0");
            fillMetricMap(metrics, rows);
        }
        catch (Exception ex)
        {
            log.debug("Load transfer metric failed", ex);
        }
        return metrics;
    }

    private Map<Long, Long> loadPopularityMetricCounts()
    {
        ensureFrontGameStatTable();
        Map<Long, Long> metrics = new HashMap<Long, Long>();
        try
        {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select g.game_id, (coalesce(s.view_count, 0) + greatest(coalesce(s.transfer_count, 0), coalesce(l.transfer_count, 0)) * 6) as metric "
                    + "from gk_game g "
                    + "left join " + TABLE_FRONT_GAME_STAT + " s on s.game_id = g.game_id "
                    + "left join (select game_id, count(1) as transfer_count from gk_user_library group by game_id) l on l.game_id = g.game_id "
                    + "where (coalesce(s.view_count, 0) + greatest(coalesce(s.transfer_count, 0), coalesce(l.transfer_count, 0)) * 6) > 0");
            fillMetricMap(metrics, rows);
        }
        catch (Exception ex)
        {
            log.debug("Load popularity metric failed", ex);
        }
        return metrics;
    }

    private List<GkGame> selectTopGamesByMetric(List<GkGame> source, int limit, String boardType, Map<Long, Long> metrics)
    {
        if (source == null || source.isEmpty() || limit <= 0)
        {
            return Collections.emptyList();
        }
        List<GkGame> games = new ArrayList<GkGame>(source);
        games.sort((left, right) -> compareGamesForMetricRank(left, right, boardType, metrics));
        return games.stream().limit(limit).collect(Collectors.toList());
    }

    private Map<String, List<GkGame>> buildSmartCategoryGames(List<GkGame> games)
    {
        Map<String, List<GkGame>> groups = new LinkedHashMap<String, List<GkGame>>();
        if (games == null)
        {
            return groups;
        }
        for (GkGame game : games)
        {
            String category = resolveSmartCategory(game);
            if (StringUtils.isBlank(category))
            {
                category = "\u7cbe\u9009\u6e38\u620f";
            }
            List<GkGame> groupGames = groups.get(category);
            if (groupGames == null)
            {
                groupGames = new ArrayList<GkGame>();
                groups.put(category, groupGames);
            }
            groupGames.add(game);
        }
        Map<String, List<GkGame>> ordered = new LinkedHashMap<String, List<GkGame>>();
        for (String category : H5_CANONICAL_CATEGORIES)
        {
            List<GkGame> categoryGames = groups.get(category);
            if (categoryGames != null && !categoryGames.isEmpty())
            {
                ordered.put(category, categoryGames);
            }
        }
        for (Map.Entry<String, List<GkGame>> entry : groups.entrySet())
        {
            if (!ordered.containsKey(entry.getKey()) && !entry.getValue().isEmpty())
            {
                ordered.put(entry.getKey(), entry.getValue());
            }
        }
        return ordered;
    }

    private void syncH5CanonicalCategories()
    {
        try
        {
            Map<String, Long> categoryIds = ensureCanonicalCategoryRows();
            enforceTouchGalGalgameCategory(categoryIds.get("Galgame"));
            hideNonCanonicalH5Categories();
            invalidateFrontLookupCaches();
            invalidatePublicApiCaches("homeFeed", "rankOverview", "searchDiscovery");
        }
        catch (Exception ex)
        {
            log.warn("Sync H5 canonical categories failed", ex);
        }
    }

    private void enforceTouchGalGalgameCategory(Long galgameCategoryId)
    {
        Long categoryId = galgameCategoryId != null ? galgameCategoryId : queryCategoryIdByName("Galgame");
        if (categoryId == null)
        {
            return;
        }

        jdbcTemplate.update("update gk_category set parent_id = 0, sort_order = 1, show_in_home = '0', show_in_search = '0', status = '0', "
            + "update_by = 'h5-taxonomy', update_time = sysdate(), remark = 'H5 canonical category' where category_id = ?", categoryId);
        jdbcTemplate.update("update gk_game set primary_category_id = ?, tag_text = 'Galgame', game_type_text = 'Galgame', "
            + "update_by = 'h5-taxonomy', update_time = sysdate() where source_site_id = 1 "
            + "and (primary_category_id is null or primary_category_id <> ? or tag_text <> 'Galgame' or game_type_text <> 'Galgame')",
            categoryId, categoryId);
        jdbcTemplate.update("delete rel from gk_game_category_rel rel join gk_game g on g.game_id = rel.game_id "
            + "where g.source_site_id = 1 and rel.category_id <> ?", categoryId);
        jdbcTemplate.update("update gk_game_category_rel rel join gk_game g on g.game_id = rel.game_id "
            + "set rel.is_primary = '0', rel.sort_order = 0, rel.update_by = 'h5-taxonomy', rel.update_time = sysdate() "
            + "where g.source_site_id = 1 and rel.category_id = ?", categoryId);
        jdbcTemplate.update("insert into gk_game_category_rel "
            + "(game_id, category_id, is_primary, sort_order, create_by, create_time, update_by, update_time, remark) "
            + "select g.game_id, ?, '0', 0, 'h5-taxonomy', sysdate(), 'h5-taxonomy', sysdate(), 'TouchGal fixed Galgame category' "
            + "from gk_game g where g.source_site_id = 1 and not exists ("
            + "select 1 from gk_game_category_rel rel where rel.game_id = g.game_id and rel.category_id = ?)",
            categoryId, categoryId);
        Integer wrongCount = jdbcTemplate.queryForObject("select count(1) from gk_game g "
            + "left join gk_game_category_rel rel on rel.game_id = g.game_id and rel.category_id = ? "
            + "where g.source_site_id = 1 and (g.primary_category_id <> ? or rel.game_id is null "
            + "or g.tag_text <> 'Galgame' or g.game_type_text <> 'Galgame')",
            Integer.class, categoryId, categoryId);
        log.info("TouchGal Galgame category guard completed, categoryId={}, wrongCount={}", categoryId, wrongCount);
    }

    private void invalidateFrontLookupCaches()
    {
        publishedGamesCache = null;
        gamesByCategoryCache = null;
        categoryIdsByGameCache = null;
        homeCategoriesCache = null;
        searchCategoriesCache = null;
        activeCategoriesCache = null;
    }

    private Map<String, Long> ensureCanonicalCategoryRows()
    {
        Map<String, Long> categoryIds = new LinkedHashMap<String, Long>();
        for (int index = 0; index < H5_CANONICAL_CATEGORIES.size(); index++)
        {
            String name = H5_CANONICAL_CATEGORIES.get(index);
            String slug = "h5-" + (index + 1);
            Long existingId = queryCategoryIdByName(name);
            if (existingId == null)
            {
                jdbcTemplate.update("insert into gk_category "
                    + "(parent_id, category_name, alias_name, slug, sort_order, show_in_home, show_in_search, status, description, create_by, create_time, update_by, update_time, remark) "
                    + "values (0, ?, ?, ?, ?, '0', '0', '0', ?, 'h5-taxonomy', sysdate(), 'h5-taxonomy', sysdate(), 'H5 canonical category')",
                    name, name, slug, index + 1, "\u679c\u58f3 GAME H5 \u56fa\u5b9a\u5206\u7c7b");
                existingId = queryCategoryIdByName(name);
            }
            else
            {
                jdbcTemplate.update("update gk_category set parent_id = 0, sort_order = ?, show_in_home = '0', show_in_search = '0', status = '0', update_by = 'h5-taxonomy', update_time = sysdate(), remark = 'H5 canonical category' where category_id = ?",
                    index + 1, existingId);
            }
            if (existingId != null)
            {
                categoryIds.put(name, existingId);
            }
        }
        return categoryIds;
    }

    private Long queryCategoryIdByName(String name)
    {
        try
        {
            return jdbcTemplate.queryForObject("select category_id from gk_category where category_name = ? order by category_id asc limit 1",
                Long.class, name);
        }
        catch (Exception ex)
        {
            return null;
        }
    }

    private void hideNonCanonicalH5Categories()
    {
        String placeholders = H5_CANONICAL_CATEGORIES.stream().map(item -> "?").collect(Collectors.joining(","));
        List<Object> args = new ArrayList<Object>(H5_CANONICAL_CATEGORIES);
        args.add("h5-taxonomy");
        jdbcTemplate.update("update gk_category set show_in_home = '1', show_in_search = '1', status = '1', update_by = ?, update_time = sysdate() "
            + "where category_name not in (" + placeholders + ")", rotateCategoryArgs(args));
    }

    private Object[] rotateCategoryArgs(List<Object> args)
    {
        if (args == null || args.isEmpty())
        {
            return new Object[0];
        }
        Object updater = args.remove(args.size() - 1);
        args.add(0, updater);
        return args.toArray();
    }

    private String resolveSmartCategory(GkGame game)
    {
        return resolveCanonicalCategory(game);
    }

    private String resolveSmartSecondaryCategory(GkGame game)
    {
        List<String> tags = buildSmartGameLabels(game);
        if (tags.size() > 1)
        {
            return tags.get(1);
        }
        return buildDisplayGameType(game, buildCategoryLabel(game));
    }

    private List<String> buildSmartGameLabels(GkGame game)
    {
        LinkedHashSet<String> labels = new LinkedHashSet<String>();
        labels.add(resolveCanonicalCategory(game));
        String source = buildSmartClassifySource(game);
        addSmartMetaTags(labels, game, source);
        return new ArrayList<String>(labels).stream().limit(5).collect(Collectors.toList());
    }

    private String resolveCanonicalCategory(GkGame game)
    {
        if (game != null && game.getSourceSiteId() != null && game.getSourceSiteId().longValue() == 1L)
        {
            return "Galgame";
        }
        String source = buildSmartClassifySource(game);
        Map<String, Integer> scores = new LinkedHashMap<String, Integer>();
        for (String category : H5_CANONICAL_CATEGORIES)
        {
            scores.put(category, 0);
        }
        addCategoryScore(scores, source, "\u56fd\u98ce\u4ed9\u4fa0", 12, "\u56fd\u98ce", "\u4ed9\u4fa0", "\u6b66\u4fa0", "\u4fee\u4ed9", "\u6c5f\u6e56", "\u53e4\u98ce", "\u4e09\u56fd", "\u897f\u6e38");
        addCategoryScore(scores, source, "\u6050\u6016\u60ca\u609a", 12, "horror", "thriller", "\u6050\u6016", "\u60ca\u609a", "\u60ac\u7591", "\u7075\u5f02", "\u9b3c", "\u5669\u68a6");
        addCategoryScore(scores, source, "\u67aa\u6218\u5c04\u51fb", 10, "fps", "tps", "shooter", "\u5c04\u51fb", "\u67aa", "\u6218\u573a", "\u72d9\u51fb", "\u5f39\u5e55");
        addCategoryScore(scores, source, "\u7ade\u901f\u4f53\u80b2", 10, "racing", "race", "sports", "\u7ade\u901f", "\u8d5b\u8f66", "\u9a7e\u9a76", "\u8db3\u7403", "\u7bee\u7403", "\u4f53\u80b2");
        addCategoryScore(scores, source, "\u683c\u6597\u5bf9\u6218", 10, "fighter", "fighting", "\u683c\u6597", "\u5bf9\u6218", "\u62f3\u51fb", "\u8857\u9738");
        addCategoryScore(scores, source, "\u56de\u5408\u6218\u68cb", 10, "\u56de\u5408", "\u6218\u68cb", "turn-based", "tactics", "\u68cb");
        addCategoryScore(scores, source, "\u7b56\u7565\u6218\u7565", 9, "slg", "strategy", "rts", "\u7b56\u7565", "\u6218\u7565", "\u5373\u65f6\u6218\u7565", "\u5854\u9632", "\u5361\u724c");
        addCategoryScore(scores, source, "\u8089\u9e3d\u6e38\u620f", 10, "rogue", "roguelike", "roguelite", "\u8089\u9e3d", "\u5730\u7262");
        addCategoryScore(scores, source, "\u6a21\u62df\u7ecf\u8425", 9, "sim", "simulation", "\u6a21\u62df", "\u7ecf\u8425", "\u519c\u573a", "\u57ce\u5e02", "\u5efa\u9020", "\u7ba1\u7406");
        addCategoryScore(scores, source, "\u76ca\u667a\u4f11\u95f2", 8, "casual", "puzzle", "party", "\u4f11\u95f2", "\u76ca\u667a", "\u89e3\u8c1c", "\u97f3\u4e50", "\u6d3e\u5bf9", "\u6d88\u9664");
        addCategoryScore(scores, source, "\u89d2\u8272\u626e\u6f14", 8, "rpg", "jrpg", "\u89d2\u8272", "\u626e\u6f14", "\u5947\u5e7b");
        addCategoryScore(scores, source, "\u590d\u53e4\u7ecf\u5178", 7, "retro", "classic", "\u590d\u53e4", "\u7ecf\u5178", "\u50cf\u7d20", "\u8857\u673a", "\u91cd\u5236");
        addCategoryScore(scores, source, "\u52a8\u4f5c\u5192\u9669", 7, "action", "act", "\u52a8\u4f5c", "\u5192\u9669", "\u95ef\u5173", "\u6a2a\u7248", "\u5f00\u653e\u4e16\u754c", "\u751f\u5b58", "\u6c99\u76d2");
        String best = "\u52a8\u4f5c\u5192\u9669";
        int bestScore = Integer.MIN_VALUE;
        for (String category : H5_CANONICAL_CATEGORIES)
        {
            int score = scores.get(category);
            if (score > bestScore)
            {
                best = category;
                bestScore = score;
            }
        }
        if (bestScore <= 8 && game != null && game.getGameId() != null)
        {
            return H5_CANONICAL_CATEGORIES.get((int) (Math.abs(game.getGameId()) % H5_CANONICAL_CATEGORIES.size()));
        }
        return best;
    }

    private void addCategoryScore(Map<String, Integer> scores, String source, String category, int weight, String... keywords)
    {
        int score = scores.getOrDefault(category, 0);
        for (String keyword : keywords)
        {
            if (StringUtils.isNotBlank(keyword) && source.contains(keyword.toLowerCase(Locale.ROOT)))
            {
                score += weight;
            }
        }
        scores.put(category, score);
    }

    private String buildSmartClassifySource(GkGame game)
    {
        if (game == null)
        {
            return "";
        }
        return (StringUtils.defaultString(game.getGameName()) + " "
            + StringUtils.defaultString(game.getSubName()) + " "
            + StringUtils.defaultString(game.getTagText()) + " "
            + StringUtils.defaultString(game.getGameTypeText()) + " "
            + StringUtils.defaultString(game.getSummary()) + " "
            + StringUtils.defaultString(game.getDescription()) + " "
            + StringUtils.defaultString(game.getPlatformText()) + " "
            + StringUtils.defaultString(game.getLanguageText()) + " "
            + StringUtils.defaultString(game.getDeveloperName()) + " "
            + StringUtils.defaultString(game.getPublisherName())).toLowerCase(Locale.ROOT);
    }

    private void addSmartLabelByKeywords(Set<String> labels, String source, String label, String... keywords)
    {
        for (String keyword : keywords)
        {
            if (StringUtils.isNotBlank(keyword) && source.contains(keyword.toLowerCase(Locale.ROOT)))
            {
                labels.add(label);
                return;
            }
        }
    }

    private void addSmartMetaTags(Set<String> labels, GkGame game, String source)
    {
        if (StringUtils.containsIgnoreCase(StringUtils.defaultString(game == null ? null : game.getLanguageText()), "\u4e2d\u6587")
            || source.contains("\u4e2d\u6587") || source.contains("\u5b98\u4e2d"))
        {
            labels.add("\u4e2d\u6587");
        }
        if (source.contains("mod") || source.contains("\u6a21\u7ec4"))
        {
            labels.add("MOD");
        }
        if (source.contains("dlc") || source.contains("\u8d44\u6599\u7247"))
        {
            labels.add("DLC");
        }
        if (source.contains("\u50cf\u7d20") || source.contains("pixel"))
        {
            labels.add("\u50cf\u7d20");
        }
        if (source.contains("\u591a\u4eba") || source.contains("coop") || source.contains("co-op"))
        {
            labels.add("\u591a\u4eba\u8054\u673a");
        }
        if (StringUtils.containsIgnoreCase(StringUtils.defaultString(game == null ? null : game.getPlatformText()), "pc"))
        {
            labels.add("PC");
        }
    }

    private Map<Long, Long> loadFavoriteMetricCounts()
    {
        Map<Long, Long> metrics = new HashMap<Long, Long>();
        try
        {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select game_id, count(1) as metric from gk_user_favorite group by game_id");
            fillMetricMap(metrics, rows);
        }
        catch (Exception ex)
        {
            log.debug("Load favorite metric failed", ex);
        }
        return metrics;
    }

    private void fillMetricMap(Map<Long, Long> metrics, List<Map<String, Object>> rows)
    {
        for (Map<String, Object> row : rows)
        {
            Long gameId = toLong(row.get("game_id"));
            Long metric = toLong(row.get("metric"));
            if (gameId != null && metric != null)
            {
                metrics.put(gameId, metric);
            }
        }
    }

    private void syncAlgorithmRankingEntriesQuietly()
    {
        try
        {
            gkRankingEntryService.syncAlgorithmRankingEntries();
        }
        catch (Exception ex)
        {
            log.error("Sync algorithm ranking entries failed", ex);
        }
    }

    private List<GkGame> selectOverallBoardGames(String boardType, int limit)
    {
        if (limit <= 0)
        {
            return Collections.emptyList();
        }

        LinkedHashMap<Long, GkGame> ordered = new LinkedHashMap<Long, GkGame>();
        List<List<GkGame>> rankedBuckets = new ArrayList<List<GkGame>>();
        for (GkCategory category : getRankCategories())
        {
            List<GkGame> categoryGames = selectTopGamesByCategory(category.getCategoryId(), Math.max(limit, 8), boardType).stream()
                .filter(game -> isDisplayCategoryMatch(game, category.getCategoryId()))
                .collect(Collectors.toList());
            if (!categoryGames.isEmpty())
            {
                rankedBuckets.add(categoryGames);
            }
        }

        int cursor = 0;
        while (ordered.size() < limit)
        {
            boolean appended = false;
            for (List<GkGame> bucket : rankedBuckets)
            {
                if (cursor >= bucket.size())
                {
                    continue;
                }
                GkGame game = bucket.get(cursor);
                if (game != null && game.getGameId() != null && !ordered.containsKey(game.getGameId()))
                {
                    ordered.put(game.getGameId(), game);
                    appended = true;
                    if (ordered.size() >= limit)
                    {
                        break;
                    }
                }
            }
            if (!appended)
            {
                break;
            }
            cursor++;
        }

        if (ordered.size() < limit)
        {
            List<GkGame> rankedGames = new ArrayList<GkGame>(getPublishedGames());
            rankedGames.sort((left, right) -> Double.compare(scoreGameForBoard(right, boardType), scoreGameForBoard(left, boardType)));
            appendUniqueGames(ordered, rankedGames, limit);
        }
        return new ArrayList<GkGame>(ordered.values());
    }

    private List<GkGame> selectBalancedOverallBoardGames(String boardType, int limit, int perCategoryCap)
    {
        List<GkGame> rankedGames = selectOverallBoardGames(boardType, Math.max(limit * 3, 18));
        List<GkGame> interleavedGames = interleaveRankedGamesByCategory(rankedGames, limit);
        if (!interleavedGames.isEmpty())
        {
            return interleavedGames;
        }
        List<GkGame> diverseGames = selectDiverseGames(rankedGames, limit, Math.max(1, perCategoryCap));
        if (!diverseGames.isEmpty())
        {
            return diverseGames;
        }
        return rankedGames.stream().limit(limit).collect(Collectors.toList());
    }

    private List<GkGame> interleaveRankedGamesByCategory(List<GkGame> rankedGames, int limit)
    {
        if (rankedGames == null || rankedGames.isEmpty() || limit <= 0)
        {
            return Collections.emptyList();
        }
        LinkedHashMap<Long, List<GkGame>> buckets = new LinkedHashMap<Long, List<GkGame>>();
        for (GkGame game : rankedGames)
        {
            Long categoryId = resolveDisplayCategoryId(game);
            Long bucketKey = categoryId == null ? -1L : categoryId;
            buckets.computeIfAbsent(bucketKey, key -> new ArrayList<GkGame>()).add(game);
        }

        List<Long> orderedKeys = new ArrayList<Long>();
        for (GkCategory category : getRankCategories())
        {
            if (category.getCategoryId() != null && buckets.containsKey(category.getCategoryId()))
            {
                orderedKeys.add(category.getCategoryId());
            }
        }
        for (Long key : buckets.keySet())
        {
            if (!orderedKeys.contains(key))
            {
                orderedKeys.add(key);
            }
        }

        List<GkGame> result = new ArrayList<GkGame>();
        Set<Long> selectedIds = new LinkedHashSet<Long>();
        for (int round = 0; result.size() < limit; round++)
        {
            boolean added = false;
            for (Long key : orderedKeys)
            {
                List<GkGame> bucket = buckets.get(key);
                if (bucket == null || round >= bucket.size())
                {
                    continue;
                }
                GkGame game = bucket.get(round);
                if (game == null || game.getGameId() == null || selectedIds.contains(game.getGameId()))
                {
                    continue;
                }
                result.add(game);
                selectedIds.add(game.getGameId());
                added = true;
                if (result.size() >= limit)
                {
                    return result;
                }
            }
            if (!added)
            {
                break;
            }
        }

        for (GkGame game : rankedGames)
        {
            if (game == null || game.getGameId() == null || selectedIds.contains(game.getGameId()))
            {
                continue;
            }
            result.add(game);
            selectedIds.add(game.getGameId());
            if (result.size() >= limit)
            {
                break;
            }
        }
        return result;
    }

    private void appendUniqueGames(Map<Long, GkGame> target, List<GkGame> games, int limit)
    {
        for (GkGame game : games)
        {
            if (game == null || target.containsKey(game.getGameId()))
            {
                continue;
            }
            target.put(game.getGameId(), game);
            if (target.size() >= limit)
            {
                return;
            }
        }
    }

    private double scoreGameForBoard(GkGame game, String boardType)
    {
        if (game == null)
        {
            return 0D;
        }
        double ratingScore = game.getScoreValue() == null ? 860D : game.getScoreValue().doubleValue() * 100D;
        double recommendScore = isRecommended(game) ? 36D : 0D;
        double downloadScore = StringUtils.isNotBlank(game.getPrimaryDownloadUrl()) ? 28D : 0D;
        double freshnessScore = buildFreshnessScore(game);
        double varietySeed = game.getGameId() == null ? 0D : (game.getGameId() % 23);
        String type = StringUtils.defaultIfBlank(boardType, "hot_list").toLowerCase(Locale.ROOT);
        if ("heat_rising".equals(type))
        {
            return freshnessScore * 2.1D + ratingScore * 0.82D + recommendScore + varietySeed;
        }
        if ("top_downloads".equals(type))
        {
            return downloadScore * 4D + ratingScore * 0.92D + recommendScore * 1.2D + freshnessScore * 0.4D + varietySeed;
        }
        if ("top_rated".equals(type))
        {
            return ratingScore * 1.32D + recommendScore + freshnessScore * 0.35D + varietySeed * 0.4D;
        }
        return ratingScore + recommendScore * 1.1D + freshnessScore + downloadScore + varietySeed;
    }

    private double buildFreshnessScore(GkGame game)
    {
        Date target = game.getUpdateTime() != null ? game.getUpdateTime() : game.getCreateTime();
        if (target == null)
        {
            return 0D;
        }
        long diffDays = Math.max(0L, (System.currentTimeMillis() - target.getTime()) / (24L * 60L * 60L * 1000L));
        return Math.max(6D, 120D - diffDays);
    }

    private List<GkCategory> getTopCategoriesForHotScenes(int limit)
    {
        List<GkCategory> categories = getRankCategories();
        List<GkCategory> preferred = categories.stream()
            .filter(category -> selectPublishedGamesByCategory(category.getCategoryId(), 3).size() >= 3)
            .sorted((left, right) -> Integer.compare(countCategoryHeat(right), countCategoryHeat(left)))
            .limit(limit)
            .collect(Collectors.toList());
        if (!preferred.isEmpty())
        {
            return preferred;
        }
        return categories.stream()
            .sorted((left, right) -> Integer.compare(countCategoryHeat(right), countCategoryHeat(left)))
            .limit(limit)
            .collect(Collectors.toList());
    }

    private List<GkGame> selectDiverseGames(List<GkGame> rankedGames, int limit, int perCategoryCap)
    {
        if (rankedGames == null || rankedGames.isEmpty())
        {
            return Collections.emptyList();
        }
        List<GkGame> result = new ArrayList<GkGame>();
        Set<Long> selectedIds = new LinkedHashSet<Long>();
        Map<String, Integer> categoryCounter = new LinkedHashMap<String, Integer>();

        for (GkGame game : rankedGames)
        {
            if (!isSelectableForDiverseList(game, selectedIds, categoryCounter, perCategoryCap, result.size()))
            {
                continue;
            }
            result.add(game);
            selectedIds.add(game.getGameId());
            incrementCategoryCounter(categoryCounter, buildGameCategoryKeys(game, result.size() - 1));
            if (result.size() >= limit)
            {
                return result;
            }
        }

        for (GkGame game : rankedGames)
        {
            if (game == null || game.getGameId() == null || selectedIds.contains(game.getGameId()))
            {
                continue;
            }
            result.add(game);
            selectedIds.add(game.getGameId());
            if (result.size() >= limit)
            {
                break;
            }
        }
        return result;
    }

    private boolean isSelectableForDiverseList(GkGame game, Set<Long> selectedIds, Map<String, Integer> categoryCounter,
        int perCategoryCap, int currentSize)
    {
        if (game == null || game.getGameId() == null || selectedIds.contains(game.getGameId()))
        {
            return false;
        }
        List<String> keys = buildGameCategoryKeys(game, currentSize);
        if (keys.isEmpty())
        {
            return true;
        }
        for (String key : keys)
        {
            if (categoryCounter.getOrDefault(key, 0) < perCategoryCap)
            {
                return true;
            }
        }
        return false;
    }

    private void incrementCategoryCounter(Map<String, Integer> categoryCounter, List<String> keys)
    {
        for (String key : keys)
        {
            categoryCounter.put(key, categoryCounter.getOrDefault(key, 0) + 1);
        }
    }

    private List<String> buildGameCategoryKeys(GkGame game, int currentSize)
    {
        Long displayCategoryId = resolveDisplayCategoryId(game);
        if (displayCategoryId == null)
        {
            return Collections.emptyList();
        }
        return Collections.singletonList((currentSize < 4 ? "strict:" : "display:") + displayCategoryId);
    }

    private List<String> buildGameCategoryLabels(GkGame game)
    {
        if (System.currentTimeMillis() >= 0L)
        {
            if (game == null || game.getGameId() == null)
            {
                return Collections.emptyList();
            }
            LinkedHashSet<String> labels = new LinkedHashSet<String>();
            String displayCategoryLabel = resolveDisplayCategoryLabel(game);
            if (StringUtils.isNotBlank(displayCategoryLabel))
            {
                labels.add(displayCategoryLabel);
            }
            List<Long> categoryIds = getCategoryIdsByGameId(game.getGameId());
            if (categoryIds != null)
            {
                List<GkCategory> categories = getActiveCategories();
                for (Long categoryId : categoryIds)
                {
                    for (GkCategory category : categories)
                    {
                        if (categoryId != null && categoryId.equals(category.getCategoryId()) && StringUtils.isNotBlank(category.getCategoryName()))
                        {
                            labels.add(category.getCategoryName());
                        }
                    }
                }
            }
            return new ArrayList<String>(labels);
        }
        if (game == null || game.getGameId() == null)
        {
            return Collections.emptyList();
        }
        LinkedHashSet<String> labels = new LinkedHashSet<String>();
        String displayCategoryLabel = resolveDisplayCategoryLabel(game);
        if (StringUtils.isNotBlank(displayCategoryLabel))
        {
            labels.add(displayCategoryLabel);
        }
        List<Long> categoryIds = getCategoryIdsByGameId(game.getGameId());
        if (categoryIds != null)
        {
            List<GkCategory> categories = getActiveCategories();
            for (Long categoryId : categoryIds)
            {
                for (GkCategory category : categories)
                {
                    if (categoryId != null && categoryId.equals(category.getCategoryId()) && StringUtils.isNotBlank(category.getCategoryName()))
                    {
                        labels.add(category.getCategoryName());
                    }
                }
            }
        }
        if (labels.isEmpty() && StringUtils.isNotBlank(game.getCategoryName()))
        {
            labels.add(game.getCategoryName());
        }
        return new ArrayList<String>(labels);
    }

    private boolean isDisplayCategoryMatch(GkGame game, Long categoryId)
    {
        return categoryId != null && resolveAllCategoryIds(game).contains(categoryId);
    }

    private List<Long> resolveAllCategoryIds(GkGame game)
    {
        if (game == null)
        {
            return Collections.emptyList();
        }
        LinkedHashSet<Long> categoryIds = new LinkedHashSet<Long>();
        if (game.getPrimaryCategoryId() != null)
        {
            categoryIds.add(game.getPrimaryCategoryId());
        }
        if (game.getGameId() != null)
        {
            List<Long> relatedIds = getCategoryIdsByGameId(game.getGameId());
            if (relatedIds != null)
            {
                categoryIds.addAll(relatedIds);
            }
        }
        return new ArrayList<Long>(categoryIds);
    }

    private Long resolveDisplayCategoryId(GkGame game)
    {
        if (game == null)
        {
            return null;
        }
        if (game.getPrimaryCategoryId() != null)
        {
            return game.getPrimaryCategoryId();
        }
        if (game.getGameId() == null)
        {
            return null;
        }
        List<Long> categoryIds = getCategoryIdsByGameId(game.getGameId());
        return categoryIds == null || categoryIds.isEmpty() ? null : categoryIds.get(0);
    }

    private String resolveDisplayCategoryLabel(GkGame game)
    {
        Long categoryId = resolveDisplayCategoryId(game);
        if (categoryId == null)
        {
            return game == null ? null : game.getCategoryName();
        }
        for (GkCategory category : getActiveCategories())
        {
            if (categoryId.equals(category.getCategoryId()) && StringUtils.isNotBlank(category.getCategoryName()))
            {
                return category.getCategoryName();
            }
        }
        return game == null ? null : game.getCategoryName();
    }

    private int countCategoryHeat(GkCategory category)
    {
        return selectDisplayGamesByCategory(category.getCategoryId(), 256).size();
    }

    private String resolvePreferredHomeCategory(GkGame game, List<GkCategory> categories)
    {
        if (game == null)
        {
            return "未分类";
        }
        List<Long> categoryIds = getCategoryIdsByGameId(game.getGameId());
        Set<Long> activeCategoryIds = categories.stream().map(GkCategory::getCategoryId).collect(Collectors.toCollection(LinkedHashSet::new));
        for (Long categoryId : categoryIds)
        {
            if (!activeCategoryIds.contains(categoryId))
            {
                continue;
            }
            for (GkCategory category : categories)
            {
                if (categoryId.equals(category.getCategoryId()))
                {
                    return category.getCategoryName();
                }
            }
        }
        return buildCategoryLabel(game);
    }

    private String resolveSecondaryHomeCategory(GkGame game, List<GkCategory> categories)
    {
        if (game == null || categories == null || categories.isEmpty())
        {
            return null;
        }
        String preferred = resolvePreferredHomeCategory(game, categories);
        List<Long> categoryIds = getCategoryIdsByGameId(game.getGameId());
        for (Long categoryId : categoryIds)
        {
            for (GkCategory category : categories)
            {
                if (categoryId.equals(category.getCategoryId()) && !StringUtils.equals(category.getCategoryName(), preferred))
                {
                    return category.getCategoryName();
                }
            }
        }
        return null;
    }

    private List<GkGame> selectDisplayGamesByCategory(Long categoryId, int limit)
    {
        if (categoryId == null || limit <= 0)
        {
            return Collections.emptyList();
        }
        return selectPublishedGamesByCategory(categoryId, 256).stream()
            .filter(game -> isDisplayCategoryMatch(game, categoryId))
            .limit(limit)
            .collect(Collectors.toList());
    }

    private Map<String, Object> toPodiumDisplayCard(GkGame game, int rank)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", game.getGameId());
        item.put("rank", String.format("%02d", rank));
        item.put("title", game.getGameName());
        item.put("subtitle", buildRankSubtitle(game));
        item.put("cta", "查看详情");
        item.put("type", rank == 1 ? "champion" : (rank == 2 ? "silver" : "bronze"));
        item.put("buttonTone", rank == 1 ? "primary" : "soft");
        item.put("image", pickGameImage(game));
        item.put("icon", pickGameIcon(game));
        item.put("note", buildCategoryLabel(game) + " / " + StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "未知大小"));
        item.put("summary", safeSummary(game));
        item.put("genre", StringUtils.defaultIfBlank(game.getGameTypeText(), buildCategoryLabel(game)));
        item.put("action", "查看详情");
        item.put("game_id", game.getGameId());
        item.put("cta", "\u67e5\u770b\u8be6\u60c5");
        item.put("action", "\u67e5\u770b\u8be6\u60c5");
        item.put("note", buildCategoryLabel(game) + " / " + StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "\u672a\u77e5\u5927\u5c0f"));
        return item;
    }

    private Map<String, Object> toRankListDisplayCard(GkGame game, int rank)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", game.getGameId());
        item.put("rank", String.format("%02d", rank));
        item.put("title", game.getGameName());
        item.put("meta", buildCategoryLabel(game) + " / " + StringUtils.defaultIfBlank(game.getInitialVersionName(), "1.0"));
        item.put("rating", formatScore(game));
        item.put("button", "查看详情");
        item.put("accentA", rank <= 3 ? "#f4b63f" : "#00c0aa");
        item.put("accentB", rank % 2 == 0 ? "#7de4ee" : "#5fd0ff");
        item.put("image", pickGameImage(game));
        item.put("game_id", game.getGameId());
        item.put("button", "\u67e5\u770b\u8be6\u60c5");
        return item;
    }

    private Map<String, Object> toResolvedCategoryCard(GkCategory category)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", category.getCategoryId());
        item.put("title", category.getCategoryName());
        item.put("image", pickCategoryImage(category));
        return item;
    }

    private String pickCategoryImage(GkCategory category)
    {
        String directImage = normalizePublicMediaUrl(StringUtils.defaultIfBlank(category.getCoverUrl(), category.getIconUrl()));
        if (StringUtils.isNotBlank(directImage))
        {
            return directImage;
        }
        List<GkGame> games = selectTopGamesByCategory(category.getCategoryId(), 1, "hot_list");
        if (!games.isEmpty())
        {
            return pickGameImage(games.get(0));
        }
        List<GkGame> fallbackGames = getPublishedGames();
        return fallbackGames.isEmpty() ? "" : pickGameImage(fallbackGames.get(0));
    }

    private List<Map<String, Object>> getUpcomingPreviewCards(GkRankingBoard board, int limit)
    {
        GkRankingEntry query = new GkRankingEntry();
        query.setBoardId(board.getBoardId());
        query.setStatus("0");
        return gkRankingEntryMapper.selectRankingEntryList(query).stream()
            .filter(entry -> StringUtils.equalsIgnoreCase(StringUtils.defaultIfBlank(entry.getDisplayScene(), "main"), "upcoming"))
            .sorted(Comparator.comparing(entry -> entry.getRankNo() == null ? Integer.MAX_VALUE : entry.getRankNo()))
            .limit(limit)
            .map(this::toUpcomingPreviewCard)
            .filter(item -> item != null)
            .collect(Collectors.toList());
    }

    private Map<String, Object> toUpcomingPreviewCard(GkRankingEntry entry)
    {
        GkGame game = gkGameMapper.selectGameById(entry.getGameId());
        if (game == null)
        {
            return null;
        }
        Map<String, Object> card = toUpcomingCard(game);
        card.put("id", entry.getEntryId());
        card.put("title", game.getGameName());
        card.put("subtitle", StringUtils.defaultIfBlank(entry.getRecommendText(), safeSummary(game)));
        card.put("badge", "\u6f5c\u529b\u65b0\u661f");
        card.put("meta", StringUtils.defaultIfBlank(game.getPlatformText(), buildCategoryLabel(game)));
        card.put("image", normalizePublicMediaUrl(StringUtils.defaultIfBlank(entry.getDisplayCoverUrl(), pickGameImage(game))));
        card.put("game_id", game.getGameId());
        return card;
    }

    private List<Map<String, Object>> buildFallbackUpcomingCards(int limit)
    {
        return gkGameMapper.selectGameList(new GkGame()).stream()
            .filter(game -> !isPublished(game) || !"confirmed".equalsIgnoreCase(StringUtils.defaultIfBlank(game.getAutoFillStatus(), "")))
            .sorted(Comparator.comparing(this::resolveUpdateTime).reversed())
            .limit(limit)
            .map(this::toUpcomingCard)
            .collect(Collectors.toList());
    }

    private List<GkGame> buildTrendingGameList(List<GkGame> games, List<GkCategory> categories, int limit)
    {
        LinkedHashMap<Long, GkGame> ordered = new LinkedHashMap<Long, GkGame>();
        List<Map<String, Object>> stats = gkFrontSearchStatMapper.selectTopSearchStats(Math.max(limit * 2, 10));
        for (Map<String, Object> stat : stats)
        {
            Long gameId = toLong(stat == null ? null : stat.get("gameId"));
            if (gameId == null)
            {
                continue;
            }
            GkGame game = gkGameMapper.selectGameById(gameId);
            if (game != null && isPublished(game))
            {
                ordered.put(game.getGameId(), game);
            }
            if (ordered.size() >= limit)
            {
                break;
            }
        }
        if (ordered.size() < limit)
        {
            appendUniqueGames(ordered, buildMixedCategoryGames(categories, 2, limit * 3), limit);
        }
        return new ArrayList<GkGame>(ordered.values());
    }

    private String buildSearchHeatText(GkGame game, int rankOffset)
    {
        List<Map<String, Object>> stats = gkFrontSearchStatMapper.selectTopSearchStats(20);
        for (Map<String, Object> stat : stats)
        {
            Long gameId = toLong(stat.get("gameId"));
            if (game != null && game.getGameId() != null && game.getGameId().equals(gameId))
            {
                Number searchCount = (Number) stat.get("searchCount");
                int count = searchCount == null ? 0 : searchCount.intValue();
                return count > 0 ? count + " \u6b21\u641c\u7d22" : buildHeatText(game, rankOffset);
            }
        }
        return buildHeatText(game, rankOffset);
    }

    private boolean isRecentGame(GkGame game, int days)
    {
        if (game == null || game.getCreateTime() == null)
        {
            return false;
        }
        long ageMs = System.currentTimeMillis() - game.getCreateTime().getTime();
        return ageMs >= 0 && ageMs <= days * 24L * 60L * 60L * 1000L;
    }

    private List<GkGame> buildNewestDiscoverGames(List<GkCategory> categories, int limit)
    {
        LinkedHashMap<Long, GkGame> ordered = new LinkedHashMap<Long, GkGame>();
        List<GkCategory> sourceCategories = categories == null || categories.isEmpty() ? getSearchCategories() : categories;
        for (GkCategory category : sourceCategories)
        {
            List<GkGame> categoryGames = new ArrayList<GkGame>(selectDisplayGamesByCategory(category.getCategoryId(), 8));
            categoryGames.sort(Comparator.comparing(this::resolveUpdateTime).reversed());
            appendUniqueGames(ordered, categoryGames, limit);
            if (ordered.size() >= limit)
            {
                break;
            }
        }
        if (ordered.size() < limit)
        {
            List<GkGame> newest = new ArrayList<GkGame>(getPublishedGames());
            newest.sort(Comparator.comparing(this::resolveUpdateTime).reversed());
            appendUniqueGames(ordered, newest, limit);
        }
        return new ArrayList<GkGame>(ordered.values());
    }

    private List<Map<String, Object>> buildDiscoverCategorySections(List<GkCategory> categories)
    {
        List<Map<String, Object>> sections = new ArrayList<Map<String, Object>>();
        List<GkCategory> sourceCategories = categories == null || categories.isEmpty() ? getSearchCategories() : categories;
        for (GkCategory category : sourceCategories)
        {
            List<GkGame> categoryGames = new ArrayList<GkGame>(selectDisplayGamesByCategory(category.getCategoryId(), 500));
            if (categoryGames.isEmpty())
            {
                continue;
            }
            categoryGames.sort(Comparator.comparing(this::resolveUpdateTime).reversed());
            List<Map<String, Object>> items = categoryGames.stream()
                .map(this::toDiscoverCard)
                .collect(Collectors.toList());
            Map<String, Object> section = toResolvedCategoryCard(category);
            section.put("key", category.getCategoryName());
            section.put("count", Integer.valueOf(categoryGames.size()));
            section.put("items", items);
            sections.add(section);
        }
        return sections;
    }

    private List<Map<String, Object>> buildHomeRecommendationGroups(List<GkCategory> categories)
    {
        List<Map<String, Object>> groups = new ArrayList<Map<String, Object>>();
        for (GkCategory category : categories)
        {
            List<GkGame> games = selectTopGamesByCategory(category.getCategoryId(), 40, "hot_list");
            if (games.isEmpty())
            {
                continue;
            }
            List<Map<String, Object>> items = games.stream()
                .map(game -> toRecommendationCard(game, category.getCategoryName(), resolveSecondaryHomeCategory(game, categories)))
                .collect(Collectors.toList());
            Map<String, Object> group = new LinkedHashMap<String, Object>();
            group.put("category", category.getCategoryName());
            group.put("items", items);
            groups.add(group);
        }
        return groups;
    }

    private void recordSearchHit(String keyword, GkGame game)
    {
        if (game == null || game.getGameId() == null)
        {
            return;
        }
        gkFrontSearchStatMapper.recordSearch(game.getGameId(), game.getGameName(), StringUtils.defaultString(keyword).trim());
    }

    private GkGame selectBestSearchStatTarget(List<GkGame> matched, String normalizedKeyword)
    {
        if (matched == null || matched.isEmpty())
        {
            return null;
        }
        return matched.stream()
            .filter(game -> game != null && game.getGameId() != null)
            .sorted((left, right) -> Double.compare(scoreSearchMatch(right, normalizedKeyword), scoreSearchMatch(left, normalizedKeyword)))
            .findFirst()
            .orElse(null);
    }

    private double scoreSearchMatch(GkGame game, String normalizedKeyword)
    {
        if (game == null)
        {
            return 0D;
        }
        String keyword = StringUtils.defaultString(normalizedKeyword).toLowerCase(Locale.ROOT);
        String gameName = StringUtils.defaultString(game.getGameName()).toLowerCase(Locale.ROOT);
        double score = 0D;
        if (StringUtils.isBlank(keyword))
        {
            return score;
        }
        if (StringUtils.equals(gameName, keyword))
        {
            score += 1000D;
        }
        else if (StringUtils.startsWith(gameName, keyword))
        {
            score += 450D;
        }
        else if (StringUtils.contains(gameName, keyword))
        {
            score += 240D;
        }
        score += game.getScoreValue() == null ? 0D : game.getScoreValue().doubleValue() * 10D;
        score += StringUtils.isNotBlank(game.getPrimaryDownloadUrl()) ? 20D : 0D;
        score += isRecommended(game) ? 18D : 0D;
        score += buildFreshnessScore(game) * 0.2D;
        return score;
    }

    private Date resolveUpdateTime(GkGame game)
    {
        return game.getUpdateTime() != null ? game.getUpdateTime() : game.getCreateTime();
    }

    private int compareNewestGames(GkGame left, GkGame right)
    {
        Date leftTime = left == null ? null : resolveUpdateTime(left);
        Date rightTime = right == null ? null : resolveUpdateTime(right);
        if (leftTime != null && rightTime != null)
        {
            int result = rightTime.compareTo(leftTime);
            if (result != 0)
            {
                return result;
            }
        }
        else if (leftTime == null && rightTime != null)
        {
            return 1;
        }
        else if (leftTime != null)
        {
            return -1;
        }
        Long leftId = left == null ? null : left.getGameId();
        Long rightId = right == null ? null : right.getGameId();
        return Long.compare(rightId == null ? 0L : rightId.longValue(), leftId == null ? 0L : leftId.longValue());
    }

    private Map<String, Object> toHeroSlide(GkGame game)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", game.getGameId());
        item.put("image", pickGameImage(game));
        item.put("label", buildCategoryLabel(game));
        item.put("theme", isRecommended(game) ? "gold" : "ocean");
        item.put("title", game.getGameName());
        item.put("summary", safeSummary(game));
        item.put("cta", "查看详情");
        item.put("game_id", game.getGameId());
        return item;
    }

    private List<Map<String, Object>> buildRemoteHeroSlides()
    {
        List<GkRemoteBanner> banners = mergeRemoteHeroBanners();
        List<Map<String, Object>> slides = new ArrayList<Map<String, Object>>();
        for (GkRemoteBanner banner : banners)
        {
            Map<String, Object> slide = toRemoteHeroSlide(banner);
            if (slide != null)
            {
                slides.add(slide);
            }
        }
        return slides;
    }

    private List<GkRemoteBanner> mergeRemoteHeroBanners()
    {
        LinkedHashMap<Long, GkRemoteBanner> merged = new LinkedHashMap<Long, GkRemoteBanner>();
        appendRemoteHeroBanners(merged, remoteBannerService.selectActiveRemoteBannerList(), 3);
        if (merged.size() < 3)
        {
            GkRemoteBanner query = new GkRemoteBanner();
            query.setStatus("0");
            appendRemoteHeroBanners(merged, remoteBannerService.selectRemoteBannerList(query), 3);
        }
        if (merged.size() < 3)
        {
            appendRemoteHeroBanners(merged, remoteBannerService.selectRemoteBannerList(new GkRemoteBanner()), 3);
        }
        return new ArrayList<GkRemoteBanner>(merged.values());
    }

    private void appendRemoteHeroBanners(LinkedHashMap<Long, GkRemoteBanner> target, List<GkRemoteBanner> source, int limit)
    {
        if (source == null || source.isEmpty())
        {
            return;
        }
        for (GkRemoteBanner banner : source)
        {
            if (banner == null || banner.getBannerId() == null || target.containsKey(banner.getBannerId()))
            {
                continue;
            }
            target.put(banner.getBannerId(), banner);
            if (target.size() >= limit)
            {
                return;
            }
        }
    }

    private Map<String, Object> toRemoteHeroSlide(GkRemoteBanner banner)
    {
        if (banner == null)
        {
            return null;
        }

        GkGame linkedGame = banner.getLinkedGameId() == null ? null : gkGameMapper.selectGameById(banner.getLinkedGameId());

        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", banner.getBannerId());
        item.put("theme", "secondary".equalsIgnoreCase(banner.getThemeName()) ? "secondary" : "primary");
        item.put("image", resolveBannerImage(banner, linkedGame));
        item.put("label", normalizeRemoteText(resolveBannerLabel(banner, linkedGame)));
        item.put("title", normalizeRemoteText(resolveBannerTitle(banner, linkedGame)));
        item.put("summary", normalizeRemoteText(resolveBannerSummary(banner, linkedGame)));
        item.put("cta", StringUtils.defaultIfBlank(banner.getButtonText(), "查看详情"));
        item.put("target_url", StringUtils.defaultString(banner.getTargetUrl()));
        item.put("source_type", StringUtils.defaultIfBlank(banner.getSourceType(), "custom"));
        item.put("game_id", linkedGame == null ? null : linkedGame.getGameId());
        return item;
    }

    private String resolveBannerImage(GkRemoteBanner banner, GkGame linkedGame)
    {
        if (StringUtils.isNotBlank(banner.getImageUrl()))
        {
            return normalizePublicMediaUrl(banner.getImageUrl());
        }
        String linkedImage = linkedGame == null ? "" : pickGameImage(linkedGame);
        if (StringUtils.isNotBlank(linkedImage))
        {
            return linkedImage;
        }
        return firstPublishedGameImage();
    }

    private String firstPublishedGameImage()
    {
        for (GkGame game : getPublishedGames())
        {
            String image = pickGameImage(game);
            if (StringUtils.isNotBlank(image))
            {
                return image;
            }
        }
        return DEFAULT_BOOT_SPLASH_IMAGE;
    }

    private String resolveBannerLabel(GkRemoteBanner banner, GkGame linkedGame)
    {
        if (StringUtils.isNotBlank(banner.getBannerLabel()))
        {
            return banner.getBannerLabel();
        }
        return linkedGame == null ? "运营推荐" : buildCategoryLabel(linkedGame);
    }

    private String resolveBannerTitle(GkRemoteBanner banner, GkGame linkedGame)
    {
        if (StringUtils.isNotBlank(banner.getBannerTitle()))
        {
            return banner.getBannerTitle();
        }
        return linkedGame == null ? "果壳推荐" : linkedGame.getGameName();
    }

    private String resolveBannerSummary(GkRemoteBanner banner, GkGame linkedGame)
    {
        if (StringUtils.isNotBlank(banner.getBannerSummary()))
        {
            return banner.getBannerSummary();
        }
        return linkedGame == null ? "" : safeSummary(linkedGame);
    }

    private String normalizeRemoteText(String value)
    {
        String source = StringUtils.defaultString(value);
        if (!looksLikeMojibake(source))
        {
            return source;
        }
        String repaired = new String(source.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
        if (countCjk(repaired) >= countCjk(source) || containsReadableRemoteKeywords(repaired))
        {
            return repaired;
        }
        return source;
    }

    private boolean looksLikeMojibake(String value)
    {
        return StringUtils.containsAny(value, "æ", "ç", "å", "ä", "é", "è", "鍚", "鏌", "杩", "鏋");
    }

    private int countCjk(String value)
    {
        int count = 0;
        for (int index = 0; index < value.length(); index++)
        {
            char current = value.charAt(index);
            if (current >= 0x4E00 && current <= 0x9FFF)
            {
                count++;
            }
        }
        return count;
    }

    private boolean containsReadableRemoteKeywords(String value)
    {
        return StringUtils.containsAny(value, "公告", "立即查看", "查看详情", "运营推荐", "果壳推荐");
    }

    private Map<String, Object> toPopularRank(GkGame game, int rank, String categoryLabel)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", game.getGameId());
        item.put("rank", rank);
        item.put("image", pickGameImage(game));
        item.put("title", game.getGameName());
        item.put("players", buildPlayersText(game));
        item.put("trending", buildHeatText(game, 0));
        item.put("category", categoryLabel);
        item.put("category_tags", buildGameCategoryLabels(game));
        item.put("game_id", game.getGameId());
        return item;
    }

    private Map<String, Object> toFeaturedGame(GkGame game, String categoryLabel)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", game.getGameId());
        item.put("game_id", game.getGameId());
        item.put("title", game.getGameName());
        item.put("icon", pickGameIcon(game));
        item.put("pillA", StringUtils.defaultIfBlank(game.getPlatformText(), "多平台"));
        item.put("pillB", StringUtils.defaultIfBlank(game.getLanguageText(), "中文"));
        item.put("metaPrimary", StringUtils.defaultIfBlank(game.getInitialVersionName(), "1.0"));
        item.put("metaSecondary", StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "未知大小"));
        item.put("similar", categoryLabel);
        item.put("category", categoryLabel);
        item.put("pillA", StringUtils.defaultIfBlank(game.getPlatformText(), "\u591a\u5e73\u53f0"));
        item.put("pillB", StringUtils.defaultIfBlank(game.getLanguageText(), "\u4e2d\u6587"));
        item.put("metaSecondary", StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "\u672a\u77e5\u5927\u5c0f"));
        item.put("category_tags", buildGameCategoryLabels(game));
        return item;
    }

    private Map<String, Object> toRecommendationCard(GkGame game, String categoryLabel, String secondaryCategoryLabel)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", game.getGameId());
        item.put("image", pickGameImage(game));
        item.put("title", game.getGameName());
        item.put("badge", isRecommended(game) ? "编辑推荐" : buildCategoryLabel(game));
        item.put("subtitle", safeSummary(game));
        item.put("typeLabel", buildDisplayGameType(game, categoryLabel));
        item.put("size", StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "未知大小"));
        item.put("version", StringUtils.defaultIfBlank(game.getInitialVersionName(), "1.0"));
        item.put("rating", formatScore(game));
        item.put("category", categoryLabel);
        item.put("game_id", game.getGameId());
        item.put("metaSecondary", StringUtils.defaultIfBlank(secondaryCategoryLabel, categoryLabel));
        item.put("badge", isRecommended(game) ? "\u7f16\u8f91\u63a8\u8350" : buildCategoryLabel(game));
        item.put("size", StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "\u672a\u77e5\u5927\u5c0f"));
        item.put("category_tags", buildGameCategoryLabels(game));
        return item;
    }

    private Map<String, Object> toPodiumCard(GkGame game, int rank)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", game.getGameId());
        item.put("rank", rank);
        item.put("title", game.getGameName());
        item.put("subtitle", safeSummary(game));
        item.put("cta", "查看详情");
        item.put("type", buildCategoryLabel(game));
        item.put("buttonTone", rank == 1 ? "gold" : "primary");
        item.put("image", pickGameImage(game));
        item.put("game_id", game.getGameId());
        item.put("cta", "\u67e5\u770b\u8be6\u60c5");
        return item;
    }

    private Map<String, Object> toRankListCard(GkGame game, int rank)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", game.getGameId());
        item.put("rank", rank);
        item.put("title", game.getGameName());
        item.put("meta", buildCategoryLabel(game) + " / " + StringUtils.defaultIfBlank(game.getInitialVersionName(), "1.0"));
        item.put("rating", formatScore(game));
        item.put("button", "查看详情");
        item.put("accentA", rank <= 3 ? "gold" : "primary");
        item.put("accentB", rank % 2 == 0 ? "mint" : "ocean");
        item.put("image", pickGameImage(game));
        item.put("game_id", game.getGameId());
        item.put("button", "\u67e5\u770b\u8be6\u60c5");
        return item;
    }

    private Map<String, Object> toUpcomingCard(GkGame game)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", game.getGameId());
        item.put("title", game.getGameName());
        item.put("subtitle", safeSummary(game));
        item.put("badge", isRecommended(game) ? "编辑推荐" : "新游预告");
        item.put("meta", StringUtils.defaultIfBlank(game.getPlatformText(), buildCategoryLabel(game)));
        item.put("size", StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "未知大小"));
        item.put("tint", isRecommended(game) ? "gold" : "mint");
        item.put("image", pickGameImage(game));
        item.put("game_id", game.getGameId());
        item.put("badge", isRecommended(game) ? "\u7f16\u8f91\u63a8\u8350" : "\u65b0\u6e38\u9884\u544a");
        item.put("size", StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "\u672a\u77e5\u5927\u5c0f"));
        return item;
    }

    private Map<String, Object> toHotHero(GkGame game, String sceneName)
    {
        Map<String, Object> hero = new LinkedHashMap<String, Object>();
        hero.put("title", game.getGameName());
        hero.put("pulse", StringUtils.defaultIfBlank(sceneName, buildCategoryLabel(game)));
        hero.put("tagline", safeSummary(game));
        hero.put("score", formatScore(game));
        hero.put("players", buildPlayersText(game));
        hero.put("trend", buildHeatText(game, 0));
        hero.put("cover", pickGameImage(game));
        hero.put("game_id", game.getGameId());
        return hero;
    }
    private Map<String, Object> toHotListCard(GkGame game, int rank)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", game.getGameId());
        item.put("rank", rank);
        item.put("cover", pickGameImage(game));
        item.put("title", game.getGameName());
        item.put("status", buildCategoryLabel(game));
        item.put("heat", buildHeatText(game, rank));
        item.put("score", formatScore(game));
        item.put("tone", rank == 1 ? "amber" : (rank == 2 ? "violet" : "mint"));
        item.put("game_id", game.getGameId());
        return item;
    }

    private Map<String, Object> toCategoryCard(GkCategory category)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", category.getCategoryId());
        item.put("title", category.getCategoryName());
        item.put("image", normalizePublicMediaUrl(StringUtils.defaultIfBlank(category.getCoverUrl(), category.getIconUrl())));
        return item;
    }

    private Map<String, Object> toDiscoverCard(GkGame game)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", game.getGameId());
        item.put("title", game.getGameName());
        item.put("image", pickGameImage(game));
        item.put("icon", pickGameIcon(game));
        item.put("rating", formatScore(game));
        item.put("note", buildCategoryLabel(game) + " / " + StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "未知大小"));
        item.put("summary", safeSummary(game));
        item.put("genre", buildDisplayGameType(game, buildCategoryLabel(game)));
        item.put("action", "查看详情");
        item.put("game_id", game.getGameId());
        item.put("note", buildCategoryLabel(game) + " / " + StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "\u672a\u77e5\u5927\u5c0f"));
        item.put("action", "\u67e5\u770b\u8be6\u60c5");
        item.put("tags", buildGameCategoryLabels(game).stream().limit(3).collect(Collectors.toList()));
        return item;
    }

    private Map<String, Object> toSearchResultCard(GkGame game)
    {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", game.getGameId());
        item.put("image", pickGameImage(game));
        item.put("title", game.getGameName());
        item.put("badge", buildCategoryLabel(game));
        item.put("genre", buildDisplayGameType(game, buildCategoryLabel(game)));
        item.put("summary", safeSummary(game));
        item.put("version", StringUtils.defaultIfBlank(game.getInitialVersionName(), "1.0"));
        item.put("size", StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "未知大小"));
        item.put("provider", StringUtils.defaultIfBlank(game.getPrimaryDownloadProvider(), "第三方网盘"));
        item.put("game_id", game.getGameId());
        item.put("size", StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "\u672a\u77e5\u5927\u5c0f"));
        item.put("provider", StringUtils.defaultIfBlank(game.getPrimaryDownloadProvider(), "\u7b2c\u4e09\u65b9\u7f51\u76d8"));
        return item;
    }

    private Map<String, Object> toLibraryItem(GkUserLibrary library)
    {
        GkGame game = gkGameMapper.selectGameById(library.getGameId());
        if (game == null)
        {
            return null;
        }
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", library.getLibraryId());
        item.put("game_id", game.getGameId());
        item.put("title", game.getGameName());
        item.put("badge", buildLibraryBadge(library.getLibraryStatus()));
        item.put("badge_tone", buildLibraryBadgeTone(library.getLibraryStatus()));
        item.put("action", buildPrimaryAction(library));
        item.put("genre", buildDisplayGameType(game, buildCategoryLabel(game)));
        item.put("size", StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "未知大小"));
        item.put("status", library.getLibraryStatus());
        item.put("progress", estimateProgress(library.getLibraryStatus()));
        item.put("image", pickGameImage(game));
        item.put("icon", pickGameIcon(game));
        return item;
    }

    private Map<String, Object> toFavoriteItem(GkUserFavorite favorite)
    {
        GkGame game = gkGameMapper.selectGameById(favorite.getGameId());
        if (game == null)
        {
            return null;
        }
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("id", favorite.getFavoriteId());
        item.put("game_id", game.getGameId());
        item.put("title", game.getGameName());
        item.put("genre", buildDisplayGameType(game, buildCategoryLabel(game)));
        item.put("size", StringUtils.defaultIfBlank(game.getInitialFileSizeText(), "未知大小"));
        item.put("cover", pickGameImage(game));
        item.put("icon", pickGameIcon(game));
        return item;
    }

    private Map<String, Object> toClientRelease(GkClientVersion version)
    {
        Map<String, Object> release = new LinkedHashMap<String, Object>();
        release.put("id", version.getClientVersionId());
        release.put("version_name", version.getVersionName());
        release.put("version_code", version.getVersionCode());
        release.put("download_url", version.getDownloadUrl());
        release.put("release_notes", StringUtils.defaultString(version.getReleaseNotes()));
        release.put("display_name", StringUtils.defaultIfBlank(version.getDisplayName(), version.getVersionName()));
        release.put("icon_url", normalizePublicMediaUrl(version.getIconUrl()));
        release.put("hero_image_url", normalizePublicMediaUrl(version.getHeroImageUrl()));
        release.put("intro_image_url", normalizePublicMediaUrl(version.getIntroImageUrl()));
        release.put("summary_text", StringUtils.defaultString(version.getSummaryText()));
        release.put("cta_text", StringUtils.defaultIfBlank(version.getCtaText(), "立即下载"));
        release.put("force_update", "1".equals(version.getForceUpdate()));
        release.put("published_at", formatDateTime(version.getCreateTime(), null));
        return release;
    }

    private String buildDownloadHubPlatformLabel(String platform)
    {
        String normalized = StringUtils.trimToEmpty(platform).toLowerCase(Locale.ROOT);
        if ("android".equals(normalized) || "ios".equals(normalized) || "app".equals(normalized))
        {
            return "APP 端";
        }
        if ("web".equals(normalized) || "h5".equals(normalized))
        {
            return "网页端";
        }
        if ("windows".equals(normalized) || "pc".equals(normalized) || "desktop".equals(normalized) || "mac".equals(normalized))
        {
            return "电脑端";
        }
        return "其他端";
    }

    private String buildDownloadHubShortLabel(GkClientVersion version)
    {
        if ("0".equals(version.getIsCurrent()))
        {
            return "推荐版本";
        }
        return buildDownloadHubPlatformLabel(version.getPlatform());
    }

    private boolean matchesKeyword(GkGame game, String keyword)
    {
        if (StringUtils.isBlank(keyword))
        {
            return true;
        }
        String haystack = (StringUtils.defaultString(game.getGameName()) + "\n"
            + StringUtils.defaultString(game.getSummary()) + "\n"
            + StringUtils.defaultString(game.getDescription()) + "\n"
            + StringUtils.defaultString(game.getTagText()) + "\n"
            + StringUtils.defaultString(game.getCategoryName()) + "\n"
            + StringUtils.defaultString(game.getGameTypeText())).toLowerCase(Locale.ROOT);
        return haystack.contains(keyword);
    }

    private String pickGameImage(GkGame game)
    {
        if (game == null)
        {
            return "";
        }
        String coverUrl = normalizePublicMediaUrl(game.getCoverUrl());
        if (StringUtils.isNotBlank(coverUrl))
        {
            return coverUrl;
        }
        List<String> screenshots = splitScreenshots(game.getScreenshotUrlsText());
        if (!screenshots.isEmpty())
        {
            return screenshots.get(0);
        }
        return normalizePublicMediaUrl(game.getIconUrl());
    }

    private String pickGameIcon(GkGame game)
    {
        if (game == null)
        {
            return "";
        }
        return normalizePublicMediaUrl(StringUtils.defaultIfBlank(game.getIconUrl(), pickGameImage(game)));
    }

    private String normalizePublicMediaUrl(String value)
    {
        String url = StringUtils.trimToEmpty(value).replace("\\", "/");
        if (StringUtils.isBlank(url))
        {
            return "";
        }
        if (url.startsWith("//"))
        {
            return "https:" + url;
        }
        if (url.startsWith("/profile/") || url.startsWith("/img/") || url.startsWith("/assets/"))
        {
            return url;
        }
        String lowerUrl = url.toLowerCase(Locale.ROOT);
        int localProfileIndex = lowerUrl.indexOf("/profile/");
        if ((lowerUrl.startsWith("http://127.0.0.1") || lowerUrl.startsWith("https://127.0.0.1")
            || lowerUrl.startsWith("http://localhost") || lowerUrl.startsWith("https://localhost"))
            && localProfileIndex >= 0)
        {
            return url.substring(localProfileIndex);
        }
        if (lowerUrl.startsWith("profile/") || lowerUrl.startsWith("img/") || lowerUrl.startsWith("assets/"))
        {
            return "/" + url;
        }
        return url;
    }

    private String buildCategoryLabel(GkGame game)
    {
        if (System.currentTimeMillis() >= 0L)
        {
            List<String> labels = buildGameCategoryLabels(game);
            String categoryName = !labels.isEmpty() ? labels.get(0) : (game == null ? null : game.getCategoryName());
            return StringUtils.defaultIfBlank(categoryName, "\u672a\u5206\u7c7b");
        }
        return StringUtils.defaultIfBlank(game.getCategoryName(), "未分类");
    }

    private boolean isPublished(GkGame game)
    {
        return game != null && "published".equalsIgnoreCase(game.getPublishStatus());
    }

    private boolean isRecommended(GkGame game)
    {
        return game != null && "0".equals(game.getRecommendStatus());
    }

    private String safeSummary(GkGame game)
    {
        return trimText(StringUtils.defaultIfBlank(game.getSummary(), game.getDescription()), 56);
    }

    private String trimText(String text, int max)
    {
        String normalized = StringUtils.defaultString(text).replaceAll("\\s+", " ").trim();
        if (normalized.length() <= max)
        {
            return normalized;
        }
        return normalized.substring(0, max) + "...";
    }

    private String buildPlayersText(GkGame game)
    {
        if (System.currentTimeMillis() >= 0L)
        {
            long views = getFrontGameStatValue(game, "view_count");
            long transfers = getFrontGameStatValue(game, "transfer_count");
            long heat = views + transfers * 6;
            return heat > 0 ? heat + " \u70ed\u5ea6" : "\u65b0\u4e0a\u67b6";
        }
        long base = game.getGameId() == null ? 0L : game.getGameId().longValue();
        return (1200 + base * 13) + " 人在线";
    }

    private String buildRankSubtitle(GkGame game)
    {
        return StringUtils.defaultIfBlank(buildDisplayGameType(game, null), buildCategoryLabel(game))
            + " / "
            + StringUtils.defaultIfBlank(game == null ? null : game.getInitialFileSizeText(), "\u672a\u77e5\u5927\u5c0f");
    }

    private String buildHeatText(GkGame game, int rankOffset)
    {
        long views = getFrontGameStatValue(game, "view_count");
        long transfers = getFrontGameStatValue(game, "transfer_count");
        long heat = views + transfers * 6;
        if (heat > 0)
        {
            return heat + "\u70ed\u5ea6";
        }
        return formatScore(game);
    }

    private long getFrontGameStatValue(GkGame game, String columnName)
    {
        if (game == null || game.getGameId() == null)
        {
            return 0L;
        }
        if (!"view_count".equals(columnName) && !"transfer_count".equals(columnName))
        {
            return 0L;
        }
        try
        {
            ensureFrontGameStatTable();
            Long value = jdbcTemplate.queryForObject("select coalesce(" + columnName + ", 0) from " + TABLE_FRONT_GAME_STAT + " where game_id = ?",
                Long.class, game.getGameId());
            return value == null ? 0L : value.longValue();
        }
        catch (Exception ex)
        {
            return 0L;
        }
    }

    private String formatScore(GkGame game)
    {
        BigDecimal value = game == null ? null : game.getScoreValue();
        if (value == null)
        {
            value = estimateScore(game);
        }
        return SCORE_FORMAT.format(value);
    }

    private BigDecimal estimateScore(GkGame game)
    {
        if (game == null)
        {
            return new BigDecimal("8.2");
        }
        double score = 7.25D;
        score += isRecommended(game) ? 0.45D : 0D;
        score += StringUtils.isNotBlank(game.getPrimaryDownloadUrl()) ? 0.35D : 0D;
        score += splitScreenshots(game.getScreenshotUrlsText()).size() >= 3 ? 0.25D : 0D;
        score += Math.min(0.55D, buildFreshnessScore(game) / 220D);
        score += Math.min(0.35D, buildGameCategoryLabels(game).size() * 0.08D);
        score = Math.max(7.1D, Math.min(9.6D, score));
        return BigDecimal.valueOf(score);
    }

    private int buildRatingCount(GkGame game)
    {
        long base = game.getGameId() == null ? 0L : game.getGameId().longValue();
        return 300 + (int) (base % 900);
    }

    private List<String> splitScreenshots(String screenshotUrlsText)
    {
        if (StringUtils.isBlank(screenshotUrlsText))
        {
            return Collections.emptyList();
        }
        return Arrays.stream(screenshotUrlsText.split("\\r?\\n"))
            .map(this::normalizePublicMediaUrl)
            .filter(StringUtils::isNotBlank)
            .collect(Collectors.toList());
    }

    private String buildDisplayGameType(GkGame game, String fallback)
    {
        if (game == null)
        {
            return fallback;
        }
        String gameType = StringUtils.trimToEmpty(game.getGameTypeText());
        if (StringUtils.isBlank(gameType) || isOverGenericGameType(gameType))
        {
            return fallback;
        }
        List<String> tokens = splitTagTokens(gameType);
        if (tokens.isEmpty())
        {
            return fallback;
        }
        return tokens.stream().limit(3).collect(Collectors.joining(" / "));
    }

    private boolean isOverGenericGameType(String value)
    {
        List<String> tokens = splitTagTokens(value);
        if (tokens.size() < 5)
        {
            return false;
        }
        int genericHits = 0;
        for (String token : tokens)
        {
            String lower = token.toLowerCase(Locale.ROOT);
            if ("rpg".equals(lower)
                || "act".equals(lower)
                || "avg".equals(lower)
                || "slg".equals(lower)
                || "\u7b56\u7565".equals(token)
                || "\u89d2\u8272\u626e\u6f14".equals(token)
                || "\u52a8\u4f5c".equals(token)
                || "\u5192\u9669".equals(token)
                || "\u5267\u60c5".equals(token))
            {
                genericHits++;
            }
        }
        return genericHits >= 5;
    }

    private List<String> splitTagTokens(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return Collections.emptyList();
        }
        LinkedHashSet<String> tokens = new LinkedHashSet<String>();
        for (String token : value.split("[/|,;\\s]+"))
        {
            String trimmed = StringUtils.trimToEmpty(token);
            if (StringUtils.isNotBlank(trimmed) && trimmed.length() <= 12)
            {
                tokens.add(trimmed);
            }
        }
        return new ArrayList<String>(tokens);
    }

    private void addTagTokens(LinkedHashSet<String> tags, String value)
    {
        for (String token : splitTagTokens(value))
        {
            tags.add(token);
        }
    }

    private List<String> buildTags(GkGame game)
    {
        LinkedHashSet<String> tags = new LinkedHashSet<String>();
        addTagTokens(tags, buildCategoryLabel(game));
        addTagTokens(tags, buildDisplayGameType(game, null));
        addTagTokens(tags, game.getPlatformText());
        addTagTokens(tags, game.getLanguageText());
        addTagTokens(tags, game.getTagText());
        if (false && StringUtils.isNotBlank(game.getTagText()))
        {
            for (String token : game.getTagText().split("[,闂傚倷鐒︾€笛呯矙閹达富鏁嗙紒鏂挎敵|]+"))
            {
                String trimmed = token.trim();
                if (StringUtils.isNotBlank(trimmed))
                {
                    tags.add(trimmed);
                }
            }
        }
        return new ArrayList<String>(tags);
    }

    private String buildPrimaryAction(GkUserLibrary library)
    {
        if (System.currentTimeMillis() >= 0L)
        {
            if (library == null)
            {
                return "\u52a0\u5165\u6e38\u620f\u5e93";
            }
            String runtimeStatus = StringUtils.defaultIfBlank(library.getLibraryStatus(), "normal");
            if ("queued".equalsIgnoreCase(runtimeStatus))
            {
                return "\u5f00\u59cb\u4e0b\u8f7d";
            }
            if ("downloading".equalsIgnoreCase(runtimeStatus))
            {
                return "\u7ee7\u7eed\u4e0b\u8f7d";
            }
            if ("installed".equalsIgnoreCase(runtimeStatus))
            {
                return "\u7acb\u5373\u542f\u52a8";
            }
            return "\u7ee7\u7eed\u4e0b\u8f7d";
        }
        if (library == null)
        {
            return "加入游戏库";
        }
        String status = StringUtils.defaultIfBlank(library.getLibraryStatus(), "normal");
        if ("queued".equalsIgnoreCase(status))
        {
            return "开始下载";
        }
        if ("downloading".equalsIgnoreCase(status))
        {
            return "继续下载";
        }
        if ("installed".equalsIgnoreCase(status))
        {
            return "立即启动";
        }
        return "继续下载";
    }

    private String buildLibraryBadge(String status)
    {
        if ("installed".equalsIgnoreCase(status))
        {
            return "installed";
        }
        if ("downloading".equalsIgnoreCase(status))
        {
            return "downloading";
        }
        return "queued";
    }

    private String buildLibraryBadgeTone(String status)
    {
        if ("installed".equalsIgnoreCase(status))
        {
            return "gold";
        }
        if ("downloading".equalsIgnoreCase(status))
        {
            return "primary";
        }
        return "mint";
    }

    private int estimateProgress(String status)
    {
        if ("installed".equalsIgnoreCase(status))
        {
            return 100;
        }
        if ("downloading".equalsIgnoreCase(status))
        {
            return 65;
        }
        return 15;
    }

    private int countUnreadNotifications(Long userId)
    {
        SysNotice query = new SysNotice();
        List<SysNotice> notices = sysNoticeMapper.selectNoticeList(query);
        Set<Long> readIds = new HashSet<Long>(gkFrontNoticeReadMapper.selectReadNoticeIdsByUserId(userId));
        int unread = 0;
        for (SysNotice notice : notices)
        {
            if ("0".equals(notice.getStatus()) && !readIds.contains(notice.getNoticeId()))
            {
                unread++;
            }
        }
        return unread;
    }

    private GkUserProfile getOrCreateProfile(Long userId)
    {
        GkUserProfile query = new GkUserProfile();
        query.setUserId(userId);
        List<GkUserProfile> profiles = gkUserProfileMapper.selectUserProfileList(query);
        if (profiles != null && !profiles.isEmpty())
        {
            return profiles.get(0);
        }
        throw new ServiceException("Profile not found.");
    }

    private void refreshProfileStats(GkUserProfile profile)
    {
        profile.setFavoritesCount(gkUserFavoriteMapper.countByUserId(profile.getUserId()));
        profile.setLibraryCount(gkUserLibraryMapper.countByUserId(profile.getUserId()));
        profile.setUpdateBy(StringUtils.defaultIfBlank(profile.getUsername(), "front-api"));
        gkUserProfileMapper.updateUserProfile(profile);
    }

    private Long currentVersionId(Long gameId)
    {
        GkGame game = gkGameMapper.selectGameById(gameId);
        return game == null ? null : game.getCurrentVersionId();
    }

    private String formatDateTime(Date preferred, Date fallback)
    {
        Date target = preferred != null ? preferred : fallback;
        return target == null ? "" : DATE_TIME_FORMAT.format(target);
    }

    @SuppressWarnings("unused")
    private String formatDate(Date target)
    {
        return target == null ? "" : DATE_FORMAT.format(target);
    }

    private Map<String, Object> buildDefaultNotificationSettings()
    {
        Map<String, Object> defaults = new LinkedHashMap<String, Object>();
        defaults.put("global_enabled", Boolean.TRUE);
        defaults.put("game_updates", Boolean.TRUE);
        defaults.put("community_updates", Boolean.TRUE);
        defaults.put("activity_alerts", Boolean.FALSE);
        return defaults;
    }

    private Map<String, Object> parsePreferenceJson(String rawJson)
    {
        if (StringUtils.isBlank(rawJson))
        {
            return new LinkedHashMap<String, Object>();
        }
        try
        {
            return OBJECT_MAPPER.readValue(rawJson, new TypeReference<Map<String, Object>>() {});
        }
        catch (Exception ex)
        {
            return new LinkedHashMap<String, Object>();
        }
    }

    private String writePreferenceJson(Map<String, Object> payload)
    {
        try
        {
            return OBJECT_MAPPER.writeValueAsString(payload);
        }
        catch (Exception ex)
        {
            throw new ServiceException("Failed to save notification settings.");
        }
    }

    private String readString(Map<String, Object> payload, String key, String defaultValue)
    {
        if (payload == null || !payload.containsKey(key))
        {
            return defaultValue;
        }
        if (payload.get(key) == null)
        {
            return defaultValue;
        }
        String value = StringUtils.trimToEmpty(String.valueOf(payload.get(key)));
        return StringUtils.defaultIfBlank(value, defaultValue);
    }

    private boolean readBoolean(Map<String, Object> payload, String key, boolean defaultValue)
    {
        if (payload == null || !payload.containsKey(key))
        {
            return defaultValue;
        }
        Object value = payload.get(key);
        if (value instanceof Boolean)
        {
            return ((Boolean) value).booleanValue();
        }
        String normalized = StringUtils.trimToEmpty(String.valueOf(value));
        if (StringUtils.isBlank(normalized))
        {
            return defaultValue;
        }
        return "1".equals(normalized)
            || "true".equalsIgnoreCase(normalized)
            || "yes".equalsIgnoreCase(normalized)
            || "on".equalsIgnoreCase(normalized);
    }

    private String buildBadgeLevel(int libraryCount, int favoriteCount)
    {
        int achievementPoints = libraryCount * 10 + favoriteCount * 5;
        if (achievementPoints >= 420)
        {
            return "\u6bbf\u5802\u73a9\u5bb6";
        }
        if (achievementPoints >= 300)
        {
            return "\u4f20\u5947\u73a9\u5bb6";
        }
        if (achievementPoints >= 200)
        {
            return "\u8d44\u6df1\u73a9\u5bb6";
        }
        if (achievementPoints >= 120)
        {
            return "\u6838\u5fc3\u73a9\u5bb6";
        }
        if (achievementPoints >= 50)
        {
            return "\u6d3b\u8dc3\u73a9\u5bb6";
        }
        if (achievementPoints >= 15)
        {
            return "\u63a2\u7d22\u73a9\u5bb6";
        }
        return "\u65b0\u624b\u73a9\u5bb6";
    }
}
