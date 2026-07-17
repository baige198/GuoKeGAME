package com.ruoyi.system.service.impl;

import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.alibaba.fastjson.JSON;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.GkAutoFillRecord;
import com.ruoyi.system.domain.GkCategory;
import com.ruoyi.system.domain.GkGame;
import com.ruoyi.system.domain.GkGameAsset;
import com.ruoyi.system.domain.GkGameCategoryRel;
import com.ruoyi.system.domain.GkGameDownloadSource;
import com.ruoyi.system.domain.GkGameVersion;
import com.ruoyi.system.domain.GkScrapePayload;
import com.ruoyi.system.mapper.GkAutoFillRecordMapper;
import com.ruoyi.system.mapper.GkCategoryMapper;
import com.ruoyi.system.mapper.GkGameAssetMapper;
import com.ruoyi.system.mapper.GkGameCategoryRelMapper;
import com.ruoyi.system.mapper.GkGameDownloadSourceMapper;
import com.ruoyi.system.mapper.GkGameMapper;
import com.ruoyi.system.mapper.GkGameVersionMapper;
import com.ruoyi.system.mapper.GkRankingEntryMapper;
import com.ruoyi.system.mapper.GkUserFavoriteMapper;
import com.ruoyi.system.mapper.GkUserLibraryMapper;
import com.ruoyi.system.mapper.GkFrontSearchStatMapper;
import com.ruoyi.system.service.IGkGameService;
import com.ruoyi.system.service.IGkSingleScrapeService;

@Service
public class GkGameServiceImpl implements IGkGameService
{
    private static final String CATEGORY_PC_SLUG = "pc-games";
    private static final String CATEGORY_MOBILE_SLUG = "mobile-games";
    private static final String CATEGORY_PATCH_SLUG = "tools-patches";
    private static final String CATEGORY_MULTIPLAYER_SLUG = "multiplayer-games";
    private static final String CATEGORY_GALGAME_SLUG = "galgame";
    private static final String CATEGORY_GALGAME_NAME = "Galgame";
    private static final int MAX_AUTO_CATEGORY_COUNT = 3;
    private static final Pattern VIGAME_SCREENSHOT_PATTERN = Pattern.compile(
        "(?i)^https?://(?:(?:www\\.)?(?:vigame\\.us\\.kg|sjbyouxi\\.top)/wp-content/uploads/.*|shared\\.cdn\\.queniuqe\\.com/store_item_assets/steam/apps/.*/)"
            + "ss_[0-9a-f]+\\.1920x1080\\.(jpg|jpeg|png|webp)(?:\\?.*)?$");
    private static final Pattern YCYSHE_SCREENSHOT_PATTERN = Pattern.compile(
        "(?i)^https?://(?:shared\\.cdn\\.queniuqe\\.com|shared\\.fastly\\.steamstatic\\.com|shared\\.st\\.dl\\.eccdnx\\.com)/store_item_assets/steam/apps/\\d+/(?:[^/]+/)?ss_[0-9a-f]+\\.1920x1080\\.(jpg|jpeg|png|webp)(?:\\?.*)?$");
    private static final Pattern YCYSHE_COVER_PATTERN = Pattern.compile(
        "(?i)^https?://(?:shared\\.cdn\\.queniuqe\\.com|shared\\.fastly\\.steamstatic\\.com|shared\\.st\\.dl\\.eccdnx\\.com)/store_item_assets/steam/apps/\\d+/.+\\.(jpg|jpeg|png|webp)(?:\\?.*)?$");
    private static final Pattern CLEAN_SIZE_PATTERN = Pattern.compile("(?i)(\\d+(?:\\.\\d+)?)\\s*(TB|GB|MB|KB|GiB|MiB)");

    @Autowired
    private GkGameMapper gameMapper;

    @Autowired
    private GkGameAssetMapper gameAssetMapper;

    @Autowired
    private GkGameCategoryRelMapper gameCategoryRelMapper;

    @Autowired
    private GkGameVersionMapper gameVersionMapper;

    @Autowired
    private GkGameDownloadSourceMapper gameDownloadSourceMapper;

    @Autowired
    private GkAutoFillRecordMapper autoFillRecordMapper;

    @Autowired
    private GkRankingEntryMapper rankingEntryMapper;

    @Autowired
    private GkUserFavoriteMapper userFavoriteMapper;

    @Autowired
    private GkUserLibraryMapper userLibraryMapper;

    @Autowired
    private GkFrontSearchStatMapper frontSearchStatMapper;

    @Autowired
    private GkCategoryMapper categoryMapper;

    @Autowired
    private IGkSingleScrapeService singleScrapeService;

    @Override
    public GkGame selectGameById(Long gameId)
    {
        return gameMapper.selectGameById(gameId);
    }

    @Override
    public GkGame selectGameBySourceUrl(String sourceUrl)
    {
        return gameMapper.selectGameBySourceUrl(sourceUrl);
    }

    @Override
    public List<GkGame> selectGameList(GkGame game)
    {
        return gameMapper.selectGameList(game);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertGame(GkGame game)
    {
        int rows = gameMapper.insertGame(game);
        syncGameCategoryRelations(game, null, game.getCreateBy());
        saveScreenshots(game);
        createInitialVersionAndDownload(game);
        createAutoFillRecord(game, null, null, "pending", "pending");
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertSiteScrapedGame(GkGame game, String operator)
    {
        GkScrapePayload payload = singleScrapeService.scrapeDetail(game.getSourceSiteId(), game.getSourceUrl());
        mergeScrapePayload(game, payload, true);
        normalizeYcysheCover(game);
        ensureFallbackCategory(game);
        game.setCreateBy(operator);
        game.setUpdateBy(operator);
        game.setAutoFillStatus("pending_confirm");
        if (StringUtils.isBlank(game.getPublishStatus()))
        {
            game.setPublishStatus("draft");
        }
        if (StringUtils.isBlank(game.getRecommendStatus()))
        {
            game.setRecommendStatus("1");
        }

        int rows = gameMapper.insertGame(game);
        persistPrimaryCategory(game, payload, operator);
        syncGameCategoryRelations(game, payload, operator);
        saveScreenshots(game);
        syncCurrentVersionAndDownload(game);
        createAutoFillRecord(game, payload, "详情页已抓取并生成候选结果，等待人工确认", "scraped", "pending");
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateGame(GkGame game)
    {
        int rows = gameMapper.updateGame(game);
        syncGameCategoryRelations(game, null, game.getUpdateBy());
        saveScreenshots(game);
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int applyScrapePayloadToGame(Long gameId, GkScrapePayload payload, String updateBy)
    {
        GkGame game = gameMapper.selectGameById(gameId);
        if (game == null || payload == null)
        {
            return 0;
        }

        boolean fillBlankOnly = !"site_scrape".equalsIgnoreCase(game.getSourceType());
        mergeScrapePayload(game, payload, fillBlankOnly);
        normalizeYcysheCover(game);
        ensureFallbackCategory(game);
        game.setGameId(gameId);
        game.setUpdateBy(updateBy);
        int rows = gameMapper.updateGame(game);
        persistPrimaryCategory(game, payload, updateBy);
        syncGameCategoryRelations(game, payload, updateBy);
        saveScreenshots(game);
        syncCurrentVersionAndDownload(game);
        return rows;
    }

    @Override
    public int updateGameAutoFillStatus(Long gameId, String autoFillStatus, String updateBy)
    {
        return gameMapper.updateGameAutoFillStatus(gameId, autoFillStatus, updateBy);
    }

    @Override
    public int updateGamePublishStatus(Long gameId, String publishStatus, String updateBy)
    {
        return gameMapper.updateGamePublishStatus(gameId, publishStatus, updateBy);
    }

    @Override
    public int updateGameRecommendStatus(Long gameId, String recommendStatus, String updateBy)
    {
        return gameMapper.updateGameRecommendStatus(gameId, recommendStatus, updateBy);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int sanitizeGameScreenshots(Long gameId, String updateBy)
    {
        GkGame game = gameMapper.selectGameById(gameId);
        if (game == null)
        {
            return 0;
        }

        List<GkGameAsset> assets = gameAssetMapper.selectGameAssetByGameIdAndType(gameId, "screenshot");
        if (assets == null || assets.isEmpty())
        {
            return 0;
        }

        String current = assets.stream()
            .map(GkGameAsset::getAssetUrl)
            .filter(StringUtils::isNotBlank)
            .collect(Collectors.joining("\n"));
        String sanitized = normalizeScreenshotUrls(game.getSourceSiteId(), current);
        if (StringUtils.equals(StringUtils.trimToEmpty(current), StringUtils.trimToEmpty(sanitized)))
        {
            return 0;
        }

        game.setCreateBy(StringUtils.defaultIfBlank(game.getCreateBy(), updateBy));
        game.setUpdateBy(updateBy);
        game.setScreenshotUrlsText(sanitized);
        saveScreenshots(game);
        return 1;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteGameByIds(String ids)
    {
        String[] gameIds = Convert.toStrArray(ids);
        for (String gameIdText : gameIds)
        {
            Long gameId = Long.valueOf(gameIdText);
            GkGame game = gameMapper.selectGameById(gameId);
            if (game == null)
            {
                continue;
            }

            gameMapper.updateGameCurrentVersion(gameId, null);
            rankingEntryMapper.deleteRankingEntryByGameId(gameId);
            userFavoriteMapper.deleteFavoriteByGameId(gameId);
            userLibraryMapper.deleteLibraryByGameId(gameId);
            frontSearchStatMapper.deleteByGameId(gameId);

            GkGameVersion query = new GkGameVersion();
            query.setGameId(gameId);
            List<GkGameVersion> versions = gameVersionMapper.selectGameVersionList(query);
            for (GkGameVersion version : versions)
            {
                gameDownloadSourceMapper.deleteGameDownloadSourceByVersionId(version.getVersionId());
            }

            gameVersionMapper.deleteGameVersionByGameId(gameId);
            gameAssetMapper.deleteGameAssetByGameId(gameId);
            gameCategoryRelMapper.deleteGameCategoryRelByGameId(gameId);
            autoFillRecordMapper.deleteAutoFillRecordByGameId(gameId);
        }
        return gameMapper.deleteGameByIds(gameIds);
    }

    private void saveScreenshots(GkGame game)
    {
        gameAssetMapper.deleteGameAssetByGameIdAndType(game.getGameId(), "screenshot");
        if (StringUtils.isBlank(game.getScreenshotUrlsText()))
        {
            return;
        }

        String[] urls = normalizeScreenshotUrls(game.getSourceSiteId(), game.getScreenshotUrlsText()).split("\\r?\\n");
        int sort = 0;
        for (String url : urls)
        {
            if (StringUtils.isBlank(url))
            {
                continue;
            }

            GkGameAsset asset = new GkGameAsset();
            asset.setGameId(game.getGameId());
            asset.setAssetType("screenshot");
            asset.setAssetUrl(url.trim());
            asset.setSortOrder(sort);
            asset.setIsPrimary(sort == 0 ? "0" : "1");
            asset.setSourceSiteId(game.getSourceSiteId());
            asset.setSourceUrl(game.getSourceUrl());
            asset.setStatus("0");
            asset.setCreateBy(StringUtils.defaultIfBlank(game.getCreateBy(), game.getUpdateBy()));
            asset.setUpdateBy(StringUtils.defaultIfBlank(game.getUpdateBy(), game.getCreateBy()));
            gameAssetMapper.insertGameAsset(asset);
            sort++;
        }
    }

    private void createInitialVersionAndDownload(GkGame game)
    {
        game.setInitialFileSizeText(cleanFileSize(game.getInitialFileSizeText()));
        if (StringUtils.isBlank(game.getInitialVersionName())
            && StringUtils.isBlank(game.getInitialVersionCode())
            && StringUtils.isBlank(game.getInitialFileSizeText())
            && StringUtils.isBlank(game.getPrimaryDownloadUrl()))
        {
            return;
        }

        GkGameVersion version = new GkGameVersion();
        version.setGameId(game.getGameId());
        version.setVersionName(StringUtils.defaultIfBlank(game.getInitialVersionName(), "初始版本"));
        version.setVersionCode(game.getInitialVersionCode());
        version.setFileSizeText(game.getInitialFileSizeText());
        version.setDownloadPolicyId(game.getInitialDownloadPolicyId());
        version.setIsCurrent("0");
        version.setStatus("0");
        version.setCreateBy(game.getCreateBy());
        version.setUpdateBy(game.getUpdateBy());
        gameVersionMapper.insertGameVersion(version);

        gameMapper.updateGameCurrentVersion(game.getGameId(), version.getVersionId());

        if (StringUtils.isBlank(game.getPrimaryDownloadUrl()))
        {
            return;
        }

        GkGameDownloadSource downloadSource = new GkGameDownloadSource();
        downloadSource.setVersionId(version.getVersionId());
        downloadSource.setProviderName(StringUtils.defaultIfBlank(game.getPrimaryDownloadProvider(), "第三方网盘"));
        downloadSource.setProviderType("third_party_pan");
        downloadSource.setDownloadUrl(game.getPrimaryDownloadUrl());
        downloadSource.setExtractCode(game.getPrimaryExtractCode());
        downloadSource.setPriority(0);
        downloadSource.setIsActive("0");
        downloadSource.setCheckStatus("unknown");
        downloadSource.setCreateBy(game.getCreateBy());
        downloadSource.setUpdateBy(game.getUpdateBy());
        gameDownloadSourceMapper.insertGameDownloadSource(downloadSource);
    }

    private void syncCurrentVersionAndDownload(GkGame game)
    {
        game.setInitialFileSizeText(cleanFileSize(game.getInitialFileSizeText()));
        if (StringUtils.isBlank(game.getInitialVersionName())
            && StringUtils.isBlank(game.getInitialVersionCode())
            && StringUtils.isBlank(game.getInitialFileSizeText())
            && StringUtils.isBlank(game.getPrimaryDownloadUrl()))
        {
            return;
        }

        if (game.getCurrentVersionId() == null)
        {
            createInitialVersionAndDownload(game);
            return;
        }

        GkGameVersion version = gameVersionMapper.selectGameVersionById(game.getCurrentVersionId());
        if (version == null)
        {
            createInitialVersionAndDownload(game);
            return;
        }

        version.setUpdateBy(game.getUpdateBy());
        if (StringUtils.isNotBlank(game.getInitialVersionName()))
        {
            version.setVersionName(game.getInitialVersionName());
        }
        if (StringUtils.isNotBlank(game.getInitialVersionCode()))
        {
            version.setVersionCode(game.getInitialVersionCode());
        }
        if (StringUtils.isNotBlank(game.getInitialFileSizeText()))
        {
            version.setFileSizeText(game.getInitialFileSizeText());
        }
        if (game.getInitialDownloadPolicyId() != null)
        {
            version.setDownloadPolicyId(game.getInitialDownloadPolicyId());
        }
        gameVersionMapper.updateGameVersion(version);

        gameDownloadSourceMapper.deleteGameDownloadSourceByVersionId(version.getVersionId());
        if (StringUtils.isBlank(game.getPrimaryDownloadUrl()))
        {
            return;
        }

        GkGameDownloadSource downloadSource = new GkGameDownloadSource();
        downloadSource.setVersionId(version.getVersionId());
        downloadSource.setProviderName(StringUtils.defaultIfBlank(game.getPrimaryDownloadProvider(), "第三方网盘"));
        downloadSource.setProviderType("third_party_pan");
        downloadSource.setDownloadUrl(game.getPrimaryDownloadUrl());
        downloadSource.setExtractCode(game.getPrimaryExtractCode());
        downloadSource.setPriority(0);
        downloadSource.setIsActive("0");
        downloadSource.setCheckStatus("unknown");
        downloadSource.setCreateBy(game.getUpdateBy());
        downloadSource.setUpdateBy(game.getUpdateBy());
        gameDownloadSourceMapper.insertGameDownloadSource(downloadSource);
    }

    private void createAutoFillRecord(GkGame game, GkScrapePayload payload, String reviewNote, String fillStatus, String reviewStatus)
    {
        if (StringUtils.isBlank(game.getGameName())
            && StringUtils.isBlank(game.getSourceKeyword())
            && StringUtils.isBlank(game.getSourceUrl()))
        {
            return;
        }

        GkAutoFillRecord autoFillRecord = new GkAutoFillRecord();
        autoFillRecord.setGameId(game.getGameId());
        autoFillRecord.setSourceMode(StringUtils.defaultIfBlank(game.getSourceType(), "manual_autofill"));
        autoFillRecord.setSourceSiteId(game.getSourceSiteId());
        autoFillRecord.setInputName(game.getGameName());
        autoFillRecord.setInputDownloadUrl(game.getPrimaryDownloadUrl());
        autoFillRecord.setInputSourceUrl(game.getSourceUrl());
        autoFillRecord.setInputKeyword(game.getSourceKeyword());
        autoFillRecord.setMatchedUrl(payload != null ? payload.getMatchedUrl() : game.getSourceUrl());
        autoFillRecord.setFillResultJson(payload != null ? JSON.toJSONString(payload) : null);
        autoFillRecord.setFillStatus(fillStatus);
        autoFillRecord.setReviewStatus(reviewStatus);
        autoFillRecord.setReviewNote(reviewNote);
        autoFillRecord.setCreateBy(game.getCreateBy());
        autoFillRecord.setUpdateBy(game.getUpdateBy());
        autoFillRecordMapper.insertAutoFillRecord(autoFillRecord);
    }

    private void mergeScrapePayload(GkGame game, GkScrapePayload payload, boolean fillBlankOnly)
    {
        if (payload == null)
        {
            return;
        }

        game.setGameName(mergeValue(game.getGameName(), payload.getGameName(), fillBlankOnly));
        game.setSubName(mergeValue(game.getSubName(), payload.getSubName(), fillBlankOnly));
        game.setSummary(mergeValue(game.getSummary(), payload.getSummary(), fillBlankOnly));
        game.setDescription(mergeValue(game.getDescription(), payload.getDescription(), fillBlankOnly));
        game.setCoverUrl(mergeValue(game.getCoverUrl(), payload.getCoverUrl(), fillBlankOnly));
        game.setIconUrl(mergeValue(game.getIconUrl(), payload.getIconUrl(), fillBlankOnly));
        game.setTagText(mergeValue(game.getTagText(), payload.getTagText(), fillBlankOnly));
        game.setDeveloperName(mergeValue(game.getDeveloperName(), payload.getDeveloperName(), fillBlankOnly));
        game.setPublisherName(mergeValue(game.getPublisherName(), payload.getPublisherName(), fillBlankOnly));
        game.setPlatformText(mergeValue(game.getPlatformText(), payload.getPlatformText(), fillBlankOnly));
        game.setLanguageText(mergeValue(game.getLanguageText(), payload.getLanguageText(), fillBlankOnly));
        game.setPublishYear(mergeValue(game.getPublishYear(), payload.getPublishYear(), fillBlankOnly));
        game.setGameTypeText(mergeValue(game.getGameTypeText(), payload.getGameTypeText(), fillBlankOnly));
        game.setSystemRequirementText(mergeValue(game.getSystemRequirementText(), payload.getSystemRequirementText(), fillBlankOnly));
        game.setTechSpecText(mergeValue(game.getTechSpecText(), payload.getTechSpecText(), fillBlankOnly));

        if (game.getScoreValue() == null || !fillBlankOnly)
        {
            game.setScoreValue(payload.getScoreValue() != null ? payload.getScoreValue() : game.getScoreValue());
        }

        game.setInitialVersionName(mergeValue(game.getInitialVersionName(), payload.getInitialVersionName(), fillBlankOnly));
        game.setInitialVersionCode(mergeValue(game.getInitialVersionCode(), payload.getInitialVersionCode(), fillBlankOnly));
        game.setInitialFileSizeText(cleanFileSize(mergeValue(game.getInitialFileSizeText(), payload.getInitialFileSizeText(), fillBlankOnly)));
        game.setPrimaryDownloadUrl(mergeValue(game.getPrimaryDownloadUrl(), payload.getPrimaryDownloadUrl(), fillBlankOnly));
        game.setPrimaryExtractCode(mergeValue(game.getPrimaryExtractCode(), payload.getPrimaryExtractCode(), fillBlankOnly));
        game.setPrimaryDownloadProvider(mergeValue(game.getPrimaryDownloadProvider(), payload.getPrimaryDownloadProvider(), fillBlankOnly));

        if (!payload.getScreenshotUrls().isEmpty())
        {
            String screenshots = normalizeScreenshotUrls(game.getSourceSiteId(), payload.getScreenshotUrls().stream()
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.joining("\n")));
            if (StringUtils.isNotBlank(screenshots))
            {
                game.setScreenshotUrlsText(screenshots);
            }
        }

        applyAutoCategory(game, payload, fillBlankOnly);
    }

    private String mergeValue(String current, String scraped, boolean fillBlankOnly)
    {
        if (fillBlankOnly)
        {
            return StringUtils.isBlank(current) ? scraped : current;
        }
        return StringUtils.isNotBlank(scraped) ? scraped : current;
    }

    private String normalizeScreenshotUrls(Long sourceSiteId, String screenshotUrlsText)
    {
        if (StringUtils.isBlank(screenshotUrlsText))
        {
            return "";
        }

        return java.util.Arrays.stream(screenshotUrlsText.split("\\r?\\n"))
            .map(StringUtils::trimToEmpty)
            .filter(StringUtils::isNotBlank)
            .filter(url -> isAllowedScreenshotUrl(sourceSiteId, url))
            .distinct()
            .collect(Collectors.joining("\n"));
    }

    private void normalizeYcysheCover(GkGame game)
    {
        if (game == null || game.getSourceSiteId() == null || game.getSourceSiteId().longValue() != 4L)
        {
            return;
        }
        if (isAllowedYcysheCoverUrl(game.getCoverUrl()))
        {
            return;
        }
        for (String line : StringUtils.defaultString(game.getScreenshotUrlsText()).split("\\r?\\n"))
        {
            String url = StringUtils.trimToEmpty(line);
            if (isAllowedScreenshotUrl(game.getSourceSiteId(), url))
            {
                game.setCoverUrl(url);
                game.setIconUrl(url);
                return;
            }
        }
    }

    private boolean isAllowedScreenshotUrl(Long sourceSiteId, String url)
    {
        String lower = StringUtils.defaultString(url).toLowerCase();
        if ((sourceSiteId != null && sourceSiteId.longValue() == 2L)
            || lower.contains("vigame.us.kg")
            || lower.contains("sjbyouxi.top"))
        {
            return VIGAME_SCREENSHOT_PATTERN.matcher(StringUtils.trimToEmpty(url)).matches();
        }
        if ((sourceSiteId != null && sourceSiteId.longValue() == 4L)
            || lower.contains("ycyshe.com"))
        {
            return YCYSHE_SCREENSHOT_PATTERN.matcher(StringUtils.trimToEmpty(url)).matches();
        }
        return true;
    }

    private boolean isAllowedYcysheCoverUrl(String url)
    {
        return YCYSHE_COVER_PATTERN.matcher(StringUtils.trimToEmpty(url)).matches();
    }

    private String cleanFileSize(String text)
    {
        if (StringUtils.isBlank(text))
        {
            return null;
        }
        Matcher matcher = CLEAN_SIZE_PATTERN.matcher(text);
        if (!matcher.find())
        {
            return null;
        }
        String value = matcher.group(1).replaceAll("\\s+", "");
        String unit = matcher.group(2).toUpperCase();
        if ("GIB".equals(unit))
        {
            unit = "GB";
        }
        else if ("MIB".equals(unit))
        {
            unit = "MB";
        }
        return value + unit;
    }

    private void applyAutoCategory(GkGame game, GkScrapePayload payload, boolean fillBlankOnly)
    {
        if (fillBlankOnly && game.getPrimaryCategoryId() != null)
        {
            return;
        }

        List<GkCategory> categories = resolveDisplayCategories(game, payload);
        if (categories.isEmpty())
        {
            return;
        }
        GkCategory category = categories.get(0);
        game.setPrimaryCategoryId(category.getCategoryId());
        game.setCategoryName(category.getCategoryName());
    }

    private String detectAutoCategoryName(GkGame game, GkScrapePayload payload)
    {
        String combinedText = lowerJoin(
            game.getGameName(),
            game.getSubName(),
            game.getSummary(),
            game.getDescription(),
            game.getTagText(),
            game.getGameTypeText(),
            payload != null ? payload.getGameName() : null,
            payload != null ? payload.getSummary() : null,
            payload != null ? payload.getDescription() : null,
            payload != null ? payload.getTagText() : null,
            payload != null ? payload.getGameTypeText() : null);
        String platformText = lowerJoin(
            game.getPlatformText(),
            payload != null ? payload.getPlatformText() : null);

        if (game.getSourceSiteId() != null && game.getSourceSiteId().longValue() == 1L)
        {
            return "Galgame";
        }
        if (containsAny(combinedText, "补丁", "patch", "工具", "tool", "mod", "汉化", "修复", "修改器"))
        {
            return "工具补丁";
        }
        if (containsAny(combinedText, "galgame", "视觉小说", "恋爱", "乙女", "adv") && !containsAny(combinedText, "android", "手游"))
        {
            return "Galgame";
        }
        if (containsAny(platformText, "android", "ios", "mobile", "手游", "手机"))
        {
            return "手机游戏";
        }
        if (containsAny(combinedText, "联机", "多人", "在线", "network", "online", "multiplayer", "co-op", "合作"))
        {
            return "联机游戏";
        }
        if (containsAny(platformText, "windows", "pc", "linux", "mac", "steam"))
        {
            return "电脑游戏";
        }
        if (game.getSourceSiteId() != null
            && (game.getSourceSiteId().longValue() == 2L
                || game.getSourceSiteId().longValue() == 3L
                || game.getSourceSiteId().longValue() == 4L))
        {
            return "电脑游戏";
        }
        return null;
    }

    private String detectAutoCategoryNameResolved(GkGame game, GkScrapePayload payload)
    {
        String combinedText = lowerJoin(
            game.getGameName(),
            game.getSubName(),
            game.getSummary(),
            game.getDescription(),
            game.getTagText(),
            game.getGameTypeText(),
            payload != null ? payload.getGameName() : null,
            payload != null ? payload.getSummary() : null,
            payload != null ? payload.getDescription() : null,
            payload != null ? payload.getTagText() : null,
            payload != null ? payload.getGameTypeText() : null);
        String platformText = lowerJoin(
            game.getPlatformText(),
            payload != null ? payload.getPlatformText() : null);

        if (game.getSourceSiteId() != null && game.getSourceSiteId().longValue() == 1L)
        {
            return "Galgame";
        }
        if (containsAny(combinedText, "补丁", "patch", "工具", "tool", "mod", "汉化", "修复", "修改器"))
        {
            return "工具补丁";
        }
        if (containsAny(platformText, "android", "ios", "mobile", "手游", "手机"))
        {
            return "手机游戏";
        }
        if (containsAny(combinedText, "联机", "多人", "在线", "network", "online", "multiplayer", "co-op", "合作"))
        {
            return "联机游戏";
        }
        if (containsAny(combinedText, "galgame", "视觉小说", "恋爱", "乙女", "adv")
            && !containsAny(platformText, "android", "ios", "mobile", "手游", "手机"))
        {
            return "Galgame";
        }
        if (containsAny(platformText, "windows", "pc", "linux", "mac", "steam"))
        {
            return "电脑游戏";
        }
        if (game.getSourceSiteId() != null
            && (game.getSourceSiteId().longValue() == 2L
                || game.getSourceSiteId().longValue() == 3L
                || game.getSourceSiteId().longValue() == 4L))
        {
            return "电脑游戏";
        }
        return null;
    }

    private void persistPrimaryCategory(GkGame game, GkScrapePayload payload, String updateBy)
    {
        if (game == null || game.getGameId() == null)
        {
            return;
        }
        List<GkCategory> categories = resolveDisplayCategories(game, payload);
        if (!categories.isEmpty())
        {
            GkCategory primary = categories.get(0);
            if (payload != null || game.getPrimaryCategoryId() == null)
            {
                game.setPrimaryCategoryId(primary.getCategoryId());
                game.setCategoryName(primary.getCategoryName());
            }
        }
        if (game.getPrimaryCategoryId() == null)
        {
            return;
        }
        String displayCategory = resolveCategoryDisplayName(game, categories);
        if (StringUtils.isNotBlank(displayCategory))
        {
            game.setTagText(displayCategory);
            game.setGameTypeText(displayCategory);
            game.setCategoryName(displayCategory);
            gameMapper.updateGameCategoryDisplay(game.getGameId(), game.getPrimaryCategoryId(), displayCategory, displayCategory, updateBy);
            return;
        }
        gameMapper.updateGamePrimaryCategory(game.getGameId(), game.getPrimaryCategoryId(), updateBy);
    }

    private GkCategory resolveAutoCategory(GkGame game, GkScrapePayload payload)
    {
        List<GkCategory> categories = resolveDisplayCategories(game, payload);
        return categories.isEmpty() ? null : categories.get(0);
    }

    private List<GkCategory> resolveDisplayCategories(GkGame game, GkScrapePayload payload)
    {
        if (game != null && game.getSourceSiteId() != null && game.getSourceSiteId().longValue() == 1L)
        {
            GkCategory galgame = findCategoryByName(CATEGORY_GALGAME_NAME);
            return galgame == null ? java.util.Collections.singletonList(buildFixedCategory(5L, CATEGORY_GALGAME_NAME))
                : java.util.Collections.singletonList(galgame);
        }

        String combinedText = lowerJoin(
            game != null ? game.getGameName() : null,
            game != null ? game.getSubName() : null,
            game != null ? game.getSummary() : null,
            game != null ? game.getDescription() : null,
            game != null ? game.getTagText() : null,
            game != null ? game.getGameTypeText() : null,
            game != null ? game.getSystemRequirementText() : null,
            game != null ? game.getTechSpecText() : null,
            payload != null ? payload.getGameName() : null,
            payload != null ? payload.getSummary() : null,
            payload != null ? payload.getDescription() : null,
            payload != null ? payload.getTagText() : null,
            payload != null ? payload.getGameTypeText() : null,
            payload != null ? payload.getSystemRequirementText() : null,
            payload != null ? payload.getTechSpecText() : null);

        if (StringUtils.isBlank(combinedText))
        {
            return resolveRequiredFallbackCategories(game);
        }

        List<GkCategory> allCategories = categoryMapper.selectCategoryList(new GkCategory());
        List<CategoryScore> scored = new ArrayList<CategoryScore>();
        for (GkCategory category : allCategories)
        {
            if (category == null || category.getCategoryId() == null || !"0".equals(StringUtils.defaultString(category.getStatus(), "0")))
            {
                continue;
            }
            int score = scoreCategoryMatch(category, combinedText);
            if (score >= 5)
            {
                scored.add(new CategoryScore(category, score));
            }
        }
        scored.sort((left, right) -> {
            int result = Integer.compare(right.score, left.score);
            if (result != 0)
            {
                return result;
            }
            return Long.compare(left.category.getCategoryId(), right.category.getCategoryId());
        });

        LinkedHashMap<Long, GkCategory> categories = new LinkedHashMap<Long, GkCategory>();
        for (CategoryScore item : scored)
        {
            if (categories.size() >= MAX_AUTO_CATEGORY_COUNT)
            {
                break;
            }
            categories.put(item.category.getCategoryId(), item.category);
        }
        if (categories.isEmpty())
        {
            return resolveRequiredFallbackCategories(game);
        }
        return new ArrayList<GkCategory>(categories.values());
    }

    private List<GkCategory> resolveRequiredFallbackCategories(GkGame game)
    {
        List<GkCategory> result = new ArrayList<GkCategory>();
        if (game == null || game.getSourceSiteId() == null)
        {
            return result;
        }
        String fallbackName = null;
        if (game.getSourceSiteId().longValue() == 1L)
        {
            fallbackName = CATEGORY_GALGAME_NAME;
        }
        else if (game.getSourceSiteId().longValue() == 2L
            || game.getSourceSiteId().longValue() == 3L
            || game.getSourceSiteId().longValue() == 4L)
        {
            fallbackName = "\u52a8\u4f5c\u5192\u9669";
        }
        GkCategory category = findCategoryByName(fallbackName);
        if (category != null)
        {
            result.add(category);
        }
        return result;
    }

    private GkCategory findCategoryByName(String categoryName)
    {
        if (StringUtils.isBlank(categoryName))
        {
            return null;
        }
        if (CATEGORY_GALGAME_NAME.equalsIgnoreCase(categoryName))
        {
            GkCategory byId = categoryMapper.selectCategoryById(5L);
            if (byId != null && CATEGORY_GALGAME_NAME.equalsIgnoreCase(byId.getCategoryName()))
            {
                return byId;
            }
        }
        GkCategory query = new GkCategory();
        query.setCategoryName(categoryName);
        List<GkCategory> categories = categoryMapper.selectCategoryList(query);
        if (categories == null)
        {
            return null;
        }
        for (GkCategory category : categories)
        {
            if (category != null && StringUtils.equalsIgnoreCase(categoryName, category.getCategoryName()))
            {
                return category;
            }
        }
        return null;
    }

    private int scoreCategoryMatch(GkCategory category, String text)
    {
        String categoryName = StringUtils.defaultString(category.getCategoryName());
        if ("电脑游戏".equals(categoryName) || "手机游戏".equals(categoryName))
        {
            return 0;
        }
        int score = 0;
        if (StringUtils.isNotBlank(categoryName) && text.contains(categoryName.toLowerCase()))
        {
            score += 12;
        }
        if (StringUtils.isNotBlank(category.getAliasName()) && text.contains(category.getAliasName().toLowerCase()))
        {
            score += 8;
        }
        for (String keyword : categoryKeywords(categoryName))
        {
            if (StringUtils.isNotBlank(keyword) && text.contains(keyword.toLowerCase()))
            {
                score += keyword.length() >= 4 ? 5 : 4;
            }
        }
        return score;
    }

    private String[] categoryKeywords(String categoryName)
    {
        Map<String, String[]> keywordMap = new LinkedHashMap<String, String[]>();
        keywordMap.put("\u52a8\u4f5c\u5192\u9669", new String[] {"\u52a8\u4f5c", "\u5192\u9669", "action", "adventure", "act", "arpg", "\u5e73\u53f0", "\u6a2a\u7248", "\u95ef\u5173", "\u5f00\u653e\u4e16\u754c", "\u751f\u5b58", "\u6500\u722c", "\u5730\u4e0b", "\u6740\u624b", "\u5965\u5fb7\u8d5b", "\u5916\u4e16\u754c"});
        keywordMap.put("\u7b56\u7565\u6218\u7565", new String[] {"\u7b56\u7565", "\u6218\u7565", "strategy", "rts", "tactics", "\u6218\u4e89", "\u5854\u9632", "\u6218\u672f", "4x", "td", "\u7a7a\u7ba1", "\u5f81\u7a0b"});
        keywordMap.put("\u56fd\u98ce\u4ed9\u4fa0", new String[] {"\u56fd\u98ce", "\u4ed9\u4fa0", "\u6b66\u4fa0", "\u4fee\u4ed9", "\u7384\u5e7b", "\u6c5f\u6e56", "\u53e4\u98ce", "wuxia"});
        keywordMap.put("\u8089\u9e3d\u6e38\u620f", new String[] {"\u8089\u9e3d", "roguelike", "roguelite", "rogue", "\u5730\u7262"});
        keywordMap.put("\u7ade\u901f\u4f53\u80b2", new String[] {"\u7ade\u901f", "\u8d5b\u8f66", "\u4f53\u80b2", "racing", "race", "sports", "\u8db3\u7403", "\u7bee\u7403", "f1", "\u9a7e\u9a76", "\u51fa\u79df\u8f66"});
        keywordMap.put("\u76ca\u667a\u4f11\u95f2", new String[] {"\u76ca\u667a", "\u4f11\u95f2", "casual", "puzzle", "\u89e3\u8c1c", "\u6d88\u9664", "\u97f3\u4e50", "\u6d3e\u5bf9", "\u88c5\u4fee", "\u5931\u604b", "dating", "\u7b51\u68a6", "\u6d47\u6c34", "\u6e29\u99a8", "\u53ef\u7231", "hello kitty"});
        keywordMap.put("\u6a21\u62df\u7ecf\u8425", new String[] {"\u6a21\u62df", "\u7ecf\u8425", "simulation", "sim", "manager", "management", "\u5efa\u9020", "\u519c\u573a", "\u57ce\u5e02", "tycoon", "\u8d85\u5e02", "\u9152\u5e97", "\u7a7a\u7ba1", "\u822a\u7a7a", "\u4fee\u7406", "\u53a8\u623f", "\u53a8"});
        keywordMap.put("\u89d2\u8272\u626e\u6f14", new String[] {"\u89d2\u8272\u626e\u6f14", "rpg", "jrpg", "crpg", "arpg", "\u5267\u60c5", "\u5947\u5e7b"});
        keywordMap.put("\u683c\u6597\u5bf9\u6218", new String[] {"\u683c\u6597", "\u5bf9\u6218", "fighting", "fight", "\u62f3\u51fb", "\u8857\u9738"});
        keywordMap.put("\u67aa\u6218\u5c04\u51fb", new String[] {"\u5c04\u51fb", "\u67aa\u6218", "fps", "tps", "shooter", "shooting", "\u5f39\u5e55", "\u67aa\u68b0", "\u67aa", "\u67aa\u57df", "barrage"});
        keywordMap.put("\u6050\u6016\u60ca\u609a", new String[] {"\u6050\u6016", "\u60ca\u609a", "horror", "thriller", "\u60ac\u7591", "\u50f5\u5c38", "\u751f\u5316", "\u6076\u9b54", "\u9b3c"});
        keywordMap.put("\u590d\u53e4\u7ecf\u5178", new String[] {"\u590d\u53e4", "\u7ecf\u5178", "retro", "classic", "\u50cf\u7d20", "\u8857\u673a", "arcade", "\u91cd\u5236", "\u6000\u65e7"});
        keywordMap.put("\u56de\u5408\u6218\u68cb", new String[] {"\u56de\u5408", "\u6218\u68cb", "turn-based", "turn based", "tactical", "srpg", "\u68cb\u76d8"});
        keywordMap.put("Galgame", new String[] {"galgame", "\u89c6\u89c9\u5c0f\u8bf4", "\u604b\u7231", "\u4e59\u5973", "adv", "visual novel"});
        keywordMap.put("\u8054\u673a\u6e38\u620f", new String[] {"\u8054\u673a", "\u591a\u4eba", "\u5728\u7ebf", "\u5408\u4f5c", "multiplayer", "online", "co-op", "coop"});
        keywordMap.put("\u5de5\u5177\u8865\u4e01", new String[] {"\u8865\u4e01", "\u5de5\u5177", "mod", "patch", "\u4fee\u6539\u5668", "\u6c49\u5316", "dlc"});
        String[] keywords = keywordMap.get(categoryName);
        return keywords == null ? new String[0] : keywords;
    }
    private GkCategory buildFixedCategory(Long categoryId, String categoryName)
    {
        GkCategory category = new GkCategory();
        category.setCategoryId(categoryId);
        category.setCategoryName(categoryName);
        return category;
    }

    private String detectAutoCategorySlug(GkGame game, GkScrapePayload payload)
    {
        String combinedText = lowerJoin(
            game.getGameName(),
            game.getSubName(),
            game.getSummary(),
            game.getDescription(),
            game.getTagText(),
            game.getGameTypeText(),
            payload != null ? payload.getGameName() : null,
            payload != null ? payload.getSummary() : null,
            payload != null ? payload.getDescription() : null,
            payload != null ? payload.getTagText() : null,
            payload != null ? payload.getGameTypeText() : null);
        String platformText = lowerJoin(
            game.getPlatformText(),
            payload != null ? payload.getPlatformText() : null);

        if (game.getSourceSiteId() != null && game.getSourceSiteId().longValue() == 1L)
        {
            return CATEGORY_GALGAME_SLUG;
        }
        if (containsAny(platformText, "android", "ios", "mobile", "\u624b\u6e38", "\u624b\u673a"))
        {
            return CATEGORY_MOBILE_SLUG;
        }
        if (containsAny(combinedText, "network", "online", "multiplayer", "co-op", "\u8054\u673a", "\u591a\u4eba", "\u5728\u7ebf", "\u5408\u4f5c"))
        {
            return CATEGORY_MULTIPLAYER_SLUG;
        }
        if (game.getSourceSiteId() != null
            && (game.getSourceSiteId().longValue() == 2L
                || game.getSourceSiteId().longValue() == 3L
                || game.getSourceSiteId().longValue() == 4L))
        {
            return CATEGORY_PC_SLUG;
        }
        if (containsAny(combinedText, "patch", "tool", "mod", "\u6c49\u5316", "\u4fee\u590d", "\u5de5\u5177", "\u8865\u4e01"))
        {
            return CATEGORY_PATCH_SLUG;
        }
        if (containsAny(combinedText, "galgame", "\u89c6\u89c9\u5c0f\u8bf4", "\u604b\u7231", "\u4e59\u5973", "adv")
            && !containsAny(platformText, "android", "ios", "mobile", "\u624b\u6e38", "\u624b\u673a"))
        {
            return CATEGORY_GALGAME_SLUG;
        }
        if (containsAny(platformText, "windows", "pc", "linux", "mac", "steam"))
        {
            return CATEGORY_PC_SLUG;
        }
        return null;
    }

    private boolean containsAny(String text, String... keywords)
    {
        if (StringUtils.isBlank(text) || keywords == null)
        {
            return false;
        }
        for (String keyword : keywords)
        {
            if (StringUtils.isNotBlank(keyword) && text.contains(keyword.toLowerCase()))
            {
                return true;
            }
        }
        return false;
    }

    private String lowerJoin(String... values)
    {
        StringBuilder builder = new StringBuilder();
        if (values == null)
        {
            return StringUtils.EMPTY;
        }
        for (String value : values)
        {
            if (StringUtils.isBlank(value))
            {
                continue;
            }
            if (builder.length() > 0)
            {
                builder.append(' ');
            }
            builder.append(value.toLowerCase());
        }
        return builder.toString();
    }

    private void ensureFallbackCategory(GkGame game)
    {
        if (game == null || game.getPrimaryCategoryId() != null)
        {
            return;
        }

        List<GkCategory> categories = resolveDisplayCategories(game, null);
        if (!categories.isEmpty())
        {
            game.setPrimaryCategoryId(categories.get(0).getCategoryId());
            game.setCategoryName(categories.get(0).getCategoryName());
        }
    }

    private static class CategoryScore
    {
        private final GkCategory category;
        private final int score;

        private CategoryScore(GkCategory category, int score)
        {
            this.category = category;
            this.score = score;
        }
    }

    private void syncGameCategoryRelations(GkGame game, GkScrapePayload payload, String operator)
    {
        if (game == null || game.getGameId() == null)
        {
            return;
        }
        List<GkCategory> categories = resolveDisplayCategories(game, payload);
        if (categories.isEmpty() && game.getPrimaryCategoryId() != null)
        {
            categories = new ArrayList<GkCategory>();
            categories.add(buildFixedCategory(game.getPrimaryCategoryId(), StringUtils.defaultIfBlank(game.getCategoryName(), "")));
        }

        gameCategoryRelMapper.deleteGameCategoryRelByGameId(game.getGameId());
        int sortOrder = 0;
        for (GkCategory category : categories)
        {
            if (category == null || category.getCategoryId() == null)
            {
                continue;
            }
            GkGameCategoryRel rel = new GkGameCategoryRel();
            rel.setGameId(game.getGameId());
            rel.setCategoryId(category.getCategoryId());
            rel.setIsPrimary(sortOrder == 0 ? "0" : "1");
            rel.setSortOrder(sortOrder);
            rel.setCreateBy(operator);
            rel.setUpdateBy(operator);
            gameCategoryRelMapper.insertGameCategoryRel(rel);
            sortOrder++;
        }
    }

    private String resolveCategoryDisplayName(GkGame game, List<GkCategory> categories)
    {
        if (categories != null)
        {
            for (GkCategory category : categories)
            {
                if (category != null && StringUtils.isNotBlank(category.getCategoryName()))
                {
                    return category.getCategoryName();
                }
            }
        }
        return game == null ? null : game.getCategoryName();
    }
}
