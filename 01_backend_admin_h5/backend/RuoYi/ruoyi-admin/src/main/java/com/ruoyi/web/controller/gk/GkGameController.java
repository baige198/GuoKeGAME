package com.ruoyi.web.controller.gk;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.core.text.Convert;
import com.alibaba.fastjson.JSON;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.GkAutoFillRecord;
import com.ruoyi.system.domain.GkCategory;
import com.ruoyi.system.domain.GkDownloadPolicy;
import com.ruoyi.system.domain.GkGame;
import com.ruoyi.system.domain.GkScrapePayload;
import com.ruoyi.system.domain.GkSourceSite;
import com.ruoyi.system.service.IGkAutoFillRecordService;
import com.ruoyi.system.service.IGkCategoryService;
import com.ruoyi.system.service.IGkDownloadPolicyService;
import com.ruoyi.system.service.IGkGameService;
import com.ruoyi.system.service.IGkSourceSiteService;

@Controller
@RequestMapping("/gk/game")
public class GkGameController extends BaseController
{
    private final String prefix = "gk/game";

    @Autowired
    private IGkGameService gameService;

    @Autowired
    private IGkCategoryService categoryService;

    @Autowired
    private IGkSourceSiteService sourceSiteService;

    @Autowired
    private IGkDownloadPolicyService downloadPolicyService;

    @Autowired
    private IGkAutoFillRecordService autoFillRecordService;

    @RequiresPermissions("gk:game:view")
    @GetMapping()
    public String game(ModelMap mmap)
    {
        mmap.put("categories", categoryService.selectCategoryList(new GkCategory()));
        return prefix + "/game";
    }

    @RequiresPermissions("gk:game:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(GkGame game)
    {
        startPage();
        List<GkGame> list = gameService.selectGameList(game);
        return getDataTable(list);
    }

    @RequiresPermissions("gk:game:add")
    @GetMapping("/add")
    public String add(ModelMap mmap)
    {
        GkCategory category = new GkCategory();
        category.setStatus("0");
        mmap.put("categories", categoryService.selectCategoryList(category));

        GkSourceSite sourceSite = new GkSourceSite();
        sourceSite.setStatus("0");
        mmap.put("sourceSites", sourceSiteService.selectSourceSiteList(sourceSite));

        GkDownloadPolicy policy = new GkDownloadPolicy();
        policy.setStatus("0");
        mmap.put("policies", downloadPolicyService.selectPolicyList(policy));
        return prefix + "/add";
    }

    @RequiresPermissions("gk:game:add")
    @Log(title = "游戏管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(GkGame game)
    {
        try
        {
            String sourceType = StringUtils.defaultIfBlank(game.getSourceType(), "manual_autofill");
            game.setSourceType(sourceType);
            if ("site_scrape".equals(sourceType))
            {
                if (game.getSourceSiteId() == null)
                {
                    return AjaxResult.error("\u8bf7\u9009\u62e9\u91c7\u96c6\u7ad9\u70b9");
                }
                if (StringUtils.isBlank(game.getSourceUrl()))
                {
                    return AjaxResult.error("\u8bf7\u8f93\u5165\u7ad9\u70b9\u8be6\u60c5\u94fe\u63a5");
                }
                if (StringUtils.isBlank(game.getGameName()) && StringUtils.isBlank(game.getSourceKeyword()))
                {
                    game.setSourceKeyword(game.getSourceUrl());
                }
                game.setCreateBy(getLoginName());
                game.setUpdateBy(getLoginName());
                return toAjax(gameService.insertSiteScrapedGame(game, getLoginName()));
            }

            if (StringUtils.isBlank(game.getGameName()))
            {
                return AjaxResult.error("\u8bf7\u586b\u5199\u6e38\u620f\u540d\u79f0");
            }
            if (StringUtils.isBlank(game.getPrimaryDownloadUrl()))
            {
                return AjaxResult.error("\u8bf7\u586b\u5199\u4e0b\u8f7d\u94fe\u63a5");
            }
            game.setCreateBy(getLoginName());
            game.setUpdateBy(getLoginName());
            return toAjax(gameService.insertGame(game));
        }
        catch (Exception e)
        {
            return AjaxResult.error(e.getMessage());
        }
    }

    @RequiresPermissions("gk:game:edit")
    @GetMapping("/edit/{gameId}")
    public String edit(@PathVariable("gameId") Long gameId, ModelMap mmap)
    {
        GkCategory category = new GkCategory();
        category.setStatus("0");
        mmap.put("categories", categoryService.selectCategoryList(category));

        GkSourceSite sourceSite = new GkSourceSite();
        sourceSite.setStatus("0");
        mmap.put("sourceSites", sourceSiteService.selectSourceSiteList(sourceSite));
        mmap.put("game", gameService.selectGameById(gameId));
        mmap.put("latestFillRecord", autoFillRecordService.selectLatestAutoFillRecordByGameId(gameId));
        return prefix + "/edit";
    }

    @RequiresPermissions("gk:game:edit")
    @Log(title = "游戏管理", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(GkGame game)
    {
        game.setUpdateBy(getLoginName());
        return toAjax(gameService.updateGame(game));
    }

    @RequiresPermissions("gk:game:edit")
    @GetMapping("/fill/{gameId}")
    public String fill(@PathVariable("gameId") Long gameId, ModelMap mmap)
    {
        GkAutoFillRecord latestFillRecord = autoFillRecordService.selectLatestAutoFillRecordByGameId(gameId);
        mmap.put("game", gameService.selectGameById(gameId));
        mmap.put("fillRecords", autoFillRecordService.selectAutoFillRecordListByGameId(gameId));
        mmap.put("latestFillRecord", latestFillRecord);
        if (latestFillRecord != null && StringUtils.isNotBlank(latestFillRecord.getFillResultJson()))
        {
            mmap.put("latestFillPreview", JSON.parseObject(latestFillRecord.getFillResultJson(), GkScrapePayload.class));
        }
        return prefix + "/fill";
    }

    @RequiresPermissions("gk:game:view")
    @GetMapping("/preview/{gameId}")
    public String preview(@PathVariable("gameId") Long gameId, ModelMap mmap)
    {
        GkGame game = gameService.selectGameById(gameId);
        GkAutoFillRecord latestFillRecord = autoFillRecordService.selectLatestAutoFillRecordByGameId(gameId);
        GkScrapePayload latestFillPreview = null;
        if (latestFillRecord != null && StringUtils.isNotBlank(latestFillRecord.getFillResultJson()))
        {
            latestFillPreview = JSON.parseObject(latestFillRecord.getFillResultJson(), GkScrapePayload.class);
        }

        GkGame previewGame = buildPreviewGame(game, latestFillRecord, latestFillPreview);
        mmap.put("game", game);
        mmap.put("previewGame", previewGame);
        mmap.put("previewScreenshots", splitScreenshotUrls(previewGame != null ? previewGame.getScreenshotUrlsText() : null));
        mmap.put("latestFillRecord", latestFillRecord);
        mmap.put("latestFillPreview", latestFillPreview);
        return prefix + "/preview";
    }

    @RequiresPermissions("gk:game:view")
    @GetMapping("/media")
    public void previewMedia(String url, HttpServletResponse response)
    {
        if (StringUtils.isBlank(url))
        {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try
        {
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36");
            connection.setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8");
            connection.setRequestProperty("Referer", buildImageReferer(url));
            byte[] bytes = readBinary(connection);
            if (bytes == null || bytes.length == 0)
            {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            String contentType = connection.getContentType();
            response.setContentType(StringUtils.defaultIfBlank(contentType, "image/jpeg"));
            response.setHeader("Cache-Control", "public, max-age=600");
            response.getOutputStream().write(bytes);
        }
        catch (Exception e)
        {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @RequiresPermissions("gk:game:edit")
    @PostMapping("/fill/confirm/{gameId}")
    @ResponseBody
    public AjaxResult confirmFill(@PathVariable("gameId") Long gameId, String reviewNote)
    {
        GkGame game = gameService.selectGameById(gameId);
        if (game == null)
        {
            return AjaxResult.error("\u6e38\u620f\u4e0d\u5b58\u5728");
        }
        try
        {
            return toAjax(autoFillRecordService.markConfirmed(gameId, getLoginName(), reviewNote));
        }
        catch (Exception e)
        {
            return AjaxResult.error(e.getMessage());
        }
    }

    @RequiresPermissions("gk:game:edit")
    @PostMapping("/fill/confirmBatch")
    @ResponseBody
    public AjaxResult confirmFillBatch(String ids, String reviewNote)
    {
        Set<Long> gameIds = parseGameIds(ids);
        if (gameIds.isEmpty())
        {
            return AjaxResult.error("\u8bf7\u5148\u9009\u62e9\u9700\u8981\u4eba\u5de5\u786e\u8ba4\u7684\u6e38\u620f");
        }

        int successCount = 0;
        List<String> failedGames = new ArrayList<String>();
        for (Long gameId : gameIds)
        {
            GkGame game = gameService.selectGameById(gameId);
            if (game == null)
            {
                failedGames.add(String.valueOf(gameId));
                continue;
            }
            if (!canConfirmFill(game))
            {
                failedGames.add(game.getGameName() + "(\u72b6\u6001\u4e0d\u53ef\u786e\u8ba4)");
                continue;
            }
            try
            {
                int rows = autoFillRecordService.markConfirmed(gameId, getLoginName(), reviewNote);
                if (rows > 0)
                {
                    successCount++;
                }
                else
                {
                    failedGames.add(game.getGameName());
                }
            }
            catch (Exception e)
            {
                failedGames.add(game.getGameName());
            }
        }

        if (successCount == 0)
        {
            return AjaxResult.error(buildBatchMessage("\u6279\u91cf\u4eba\u5de5\u786e\u8ba4\u5931\u8d25", failedGames));
        }

        return AjaxResult.success(buildBatchMessage("\u5df2\u6279\u91cf\u786e\u8ba4 " + successCount + " \u4e2a\u6e38\u620f", failedGames));
    }

    @RequiresPermissions("gk:game:edit")
    @PostMapping("/fill/requeue/{gameId}")
    @ResponseBody
    public AjaxResult requeueFill(@PathVariable("gameId") Long gameId)
    {
        GkGame game = gameService.selectGameById(gameId);
        if (game == null)
        {
            return AjaxResult.error("\u6e38\u620f\u4e0d\u5b58\u5728");
        }
        try
        {
            return toAjax(autoFillRecordService.requeueFill(gameId, game, getLoginName()));
        }
        catch (Exception e)
        {
            return AjaxResult.error(e.getMessage());
        }
    }

    @RequiresPermissions("gk:game:edit")
    @PostMapping("/publish/{gameId}")
    @ResponseBody
    public AjaxResult publish(@PathVariable("gameId") Long gameId)
    {
        if (gameService.selectGameById(gameId) == null)
        {
            return AjaxResult.error("\u6e38\u620f\u4e0d\u5b58\u5728");
        }
        return toAjax(gameService.updateGamePublishStatus(gameId, "published", getLoginName()));
    }

    @RequiresPermissions("gk:game:edit")
    @PostMapping("/publishBatch")
    @ResponseBody
    public AjaxResult publishBatch(String ids)
    {
        Set<Long> gameIds = parseGameIds(ids);
        if (gameIds.isEmpty())
        {
            return AjaxResult.error("\u8bf7\u5148\u9009\u62e9\u9700\u8981\u4e0a\u67b6\u7684\u6e38\u620f");
        }

        int successCount = 0;
        List<String> failedGames = new ArrayList<String>();
        for (Long gameId : gameIds)
        {
            GkGame game = gameService.selectGameById(gameId);
            if (game == null)
            {
                failedGames.add(String.valueOf(gameId));
                continue;
            }
            int rows = gameService.updateGamePublishStatus(gameId, "published", getLoginName());
            if (rows > 0)
            {
                successCount++;
            }
            else
            {
                failedGames.add(game.getGameName());
            }
        }

        if (successCount == 0)
        {
            return AjaxResult.error(buildBatchMessage("\u6279\u91cf\u4e0a\u67b6\u5931\u8d25", failedGames));
        }

        return AjaxResult.success(buildBatchMessage("\u5df2\u6279\u91cf\u4e0a\u67b6 " + successCount + " \u4e2a\u6e38\u620f", failedGames));
    }

    @RequiresPermissions("gk:game:edit")
    @PostMapping("/offline/{gameId}")
    @ResponseBody
    public AjaxResult offline(@PathVariable("gameId") Long gameId)
    {
        if (gameService.selectGameById(gameId) == null)
        {
            return AjaxResult.error("\u6e38\u620f\u4e0d\u5b58\u5728");
        }
        return toAjax(gameService.updateGamePublishStatus(gameId, "offline", getLoginName()));
    }

    @RequiresPermissions("gk:game:edit")
    @PostMapping("/recommend/{gameId}/{recommendStatus}")
    @ResponseBody
    public AjaxResult recommend(@PathVariable("gameId") Long gameId, @PathVariable("recommendStatus") String recommendStatus)
    {
        if (gameService.selectGameById(gameId) == null)
        {
            return AjaxResult.error("\u6e38\u620f\u4e0d\u5b58\u5728");
        }
        return toAjax(gameService.updateGameRecommendStatus(gameId, recommendStatus, getLoginName()));
    }

    @RequiresPermissions("gk:game:remove")
    @Log(title = "游戏管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(gameService.deleteGameByIds(ids));
    }

    private GkGame buildPreviewGame(GkGame game, GkAutoFillRecord latestFillRecord, GkScrapePayload latestFillPreview)
    {
        if (game == null)
        {
            return null;
        }

        GkGame previewGame = copyGame(game);
        boolean preferLatestFill = latestFillRecord != null && !"confirmed".equalsIgnoreCase(latestFillRecord.getReviewStatus());
        if (!preferLatestFill || latestFillPreview == null)
        {
            return previewGame;
        }

        previewGame.setGameName(firstNonBlank(latestFillPreview.getGameName(), previewGame.getGameName()));
        previewGame.setSubName(firstNonBlank(latestFillPreview.getSubName(), previewGame.getSubName()));
        previewGame.setSummary(firstNonBlank(latestFillPreview.getSummary(), previewGame.getSummary()));
        previewGame.setDescription(firstNonBlank(latestFillPreview.getDescription(), previewGame.getDescription()));
        previewGame.setCoverUrl(firstNonBlank(latestFillPreview.getCoverUrl(), previewGame.getCoverUrl()));
        previewGame.setIconUrl(firstNonBlank(latestFillPreview.getIconUrl(), previewGame.getIconUrl()));
        previewGame.setTagText(firstNonBlank(latestFillPreview.getTagText(), previewGame.getTagText()));
        previewGame.setDeveloperName(firstNonBlank(latestFillPreview.getDeveloperName(), previewGame.getDeveloperName()));
        previewGame.setPublisherName(firstNonBlank(latestFillPreview.getPublisherName(), previewGame.getPublisherName()));
        previewGame.setPlatformText(firstNonBlank(latestFillPreview.getPlatformText(), previewGame.getPlatformText()));
        previewGame.setLanguageText(firstNonBlank(latestFillPreview.getLanguageText(), previewGame.getLanguageText()));
        previewGame.setPublishYear(firstNonBlank(latestFillPreview.getPublishYear(), previewGame.getPublishYear()));
        previewGame.setGameTypeText(firstNonBlank(latestFillPreview.getGameTypeText(), previewGame.getGameTypeText()));
        previewGame.setInitialVersionName(firstNonBlank(latestFillPreview.getInitialVersionName(), previewGame.getInitialVersionName()));
        previewGame.setInitialVersionCode(firstNonBlank(latestFillPreview.getInitialVersionCode(), previewGame.getInitialVersionCode()));
        previewGame.setInitialFileSizeText(firstNonBlank(latestFillPreview.getInitialFileSizeText(), previewGame.getInitialFileSizeText()));
        previewGame.setPrimaryDownloadUrl(firstNonBlank(latestFillPreview.getPrimaryDownloadUrl(), previewGame.getPrimaryDownloadUrl()));
        previewGame.setPrimaryExtractCode(firstNonBlank(latestFillPreview.getPrimaryExtractCode(), previewGame.getPrimaryExtractCode()));
        previewGame.setPrimaryDownloadProvider(firstNonBlank(latestFillPreview.getPrimaryDownloadProvider(), previewGame.getPrimaryDownloadProvider()));
        if (latestFillPreview.getScoreValue() != null)
        {
            previewGame.setScoreValue(latestFillPreview.getScoreValue());
        }
        if (latestFillPreview.getScreenshotUrls() != null && !latestFillPreview.getScreenshotUrls().isEmpty())
        {
            previewGame.setScreenshotUrlsText(StringUtils.join(latestFillPreview.getScreenshotUrls(), "\n"));
        }
        return previewGame;
    }

    private GkGame copyGame(GkGame game)
    {
        GkGame copied = new GkGame();
        copied.setGameId(game.getGameId());
        copied.setGameName(game.getGameName());
        copied.setSubName(game.getSubName());
        copied.setSummary(game.getSummary());
        copied.setDescription(game.getDescription());
        copied.setCoverUrl(game.getCoverUrl());
        copied.setIconUrl(game.getIconUrl());
        copied.setScreenshotUrlsText(game.getScreenshotUrlsText());
        copied.setTagText(game.getTagText());
        copied.setPrimaryCategoryId(game.getPrimaryCategoryId());
        copied.setCategoryName(game.getCategoryName());
        copied.setSourceSiteId(game.getSourceSiteId());
        copied.setSourceSiteName(game.getSourceSiteName());
        copied.setSourceType(game.getSourceType());
        copied.setSourceUrl(game.getSourceUrl());
        copied.setSourceKeyword(game.getSourceKeyword());
        copied.setDeveloperName(game.getDeveloperName());
        copied.setPublisherName(game.getPublisherName());
        copied.setPlatformText(game.getPlatformText());
        copied.setLanguageText(game.getLanguageText());
        copied.setPublishYear(game.getPublishYear());
        copied.setGameTypeText(game.getGameTypeText());
        copied.setScoreValue(game.getScoreValue());
        copied.setAutoFillStatus(game.getAutoFillStatus());
        copied.setPublishStatus(game.getPublishStatus());
        copied.setRecommendStatus(game.getRecommendStatus());
        copied.setCurrentVersionId(game.getCurrentVersionId());
        copied.setInitialVersionName(game.getInitialVersionName());
        copied.setInitialVersionCode(game.getInitialVersionCode());
        copied.setInitialFileSizeText(game.getInitialFileSizeText());
        copied.setInitialDownloadPolicyId(game.getInitialDownloadPolicyId());
        copied.setPrimaryDownloadUrl(game.getPrimaryDownloadUrl());
        copied.setPrimaryExtractCode(game.getPrimaryExtractCode());
        copied.setPrimaryDownloadProvider(game.getPrimaryDownloadProvider());
        return copied;
    }

    private String firstNonBlank(String first, String second)
    {
        return StringUtils.isNotBlank(first) ? first : second;
    }

    private List<String> splitScreenshotUrls(String screenshotUrlsText)
    {
        List<String> results = new ArrayList<String>();
        if (StringUtils.isBlank(screenshotUrlsText))
        {
            return results;
        }
        for (String value : screenshotUrlsText.split("\\r?\\n"))
        {
            if (StringUtils.isNotBlank(value))
            {
                results.add(value.trim());
            }
        }
        return results;
    }

    private byte[] readBinary(HttpURLConnection connection) throws Exception
    {
        try (InputStream inputStream = connection.getInputStream();
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
        {
            byte[] buffer = new byte[4096];
            int length;
            while ((length = inputStream.read(buffer)) != -1)
            {
                outputStream.write(buffer, 0, length);
            }
            return outputStream.toByteArray();
        }
    }

    private String buildImageReferer(String url)
    {
        try
        {
            URL target = new URL(url);
            return target.getProtocol() + "://" + target.getHost() + "/";
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private Set<Long> parseGameIds(String ids)
    {
        Set<Long> gameIds = new LinkedHashSet<Long>();
        for (String idText : Convert.toStrArray(ids))
        {
            if (StringUtils.isBlank(idText))
            {
                continue;
            }
            try
            {
                gameIds.add(Long.valueOf(idText));
            }
            catch (NumberFormatException ignored)
            {
            }
        }
        return gameIds;
    }

    private String buildBatchMessage(String prefixText, List<String> failedGames)
    {
        if (failedGames == null || failedGames.isEmpty())
        {
            return prefixText;
        }
        return prefixText + "\uff0c\u672a\u6210\u529f\u9879\uff1a" + StringUtils.join(failedGames, "\u3001");
    }

    private boolean canConfirmFill(GkGame game)
    {
        if (game == null)
        {
            return false;
        }
        return "pending_confirm".equals(game.getAutoFillStatus())
            || "scraped".equals(game.getAutoFillStatus())
            || "pending".equals(game.getAutoFillStatus());
    }
}
