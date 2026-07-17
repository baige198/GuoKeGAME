package com.ruoyi.system.service.impl;

import javax.annotation.PostConstruct;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.GkBatchScrapeItem;
import com.ruoyi.system.domain.GkBatchScrapeJob;
import com.ruoyi.system.domain.GkBatchScrapePreview;
import com.ruoyi.system.domain.GkGame;
import com.ruoyi.system.domain.GkSourceSite;
import com.ruoyi.system.mapper.GkBatchScrapeItemMapper;
import com.ruoyi.system.mapper.GkBatchScrapeJobMapper;
import com.ruoyi.system.service.IGkBatchScrapeService;
import com.ruoyi.system.service.IGkGameService;
import com.ruoyi.system.service.IGkSourceSiteService;

@Service
public class GkBatchScrapeServiceImpl implements IGkBatchScrapeService
{
    private static final String TOUCHGAL_BASE_URL = "https://www.touchgal.ink";
    private static final Pattern LINK_PATTERN = Pattern.compile("(?is)<a\\b([^>]*)href=[\"']([^\"'#]+)[\"']([^>]*)>(.*?)</a>");
    private static final Pattern POST_ITEM_PATTERN = Pattern.compile("(?is)<posts\\b[^>]*class=[\"'][^\"']*posts-item[^\"']*[\"'][^>]*>.*?</posts>");
    private static final Pattern ARTICLE_CARD_PATTERN = Pattern.compile("(?is)<article\\b[^>]*>.*?</article>");
    private static final Pattern ATTR_TITLE_PATTERN = Pattern.compile("(?is)\\b(?:title|alt|aria-label)=[\"']([^\"']+)[\"']");
    private static final Pattern IMG_ALT_PATTERN = Pattern.compile("(?is)<img\\b[^>]*(?:alt|title)=[\"']([^\"']+)[\"'][^>]*>");
    private static final Pattern TOUCHGAL_ID_PATH = Pattern.compile("/(?=[0-9a-z]{0,7}\\d)[0-9a-z]{8}/?$");
    private static final Pattern TOUCHGAL_INITIAL_GALGAMES_PATTERN = Pattern.compile("initialGalgames\\\\\":\\[(.*?)\\],\\\\\"initialTotal\\\\\":", Pattern.DOTALL);
    private static final Pattern PAGE_LABEL_PATTERN = Pattern.compile("(\\d+)\\s*/\\s*(\\d+)");
    private static final ExecutorService BATCH_EXECUTOR = Executors.newFixedThreadPool(4, r -> {
        Thread thread = new Thread(r, "gk-batch-scrape-worker");
        thread.setDaemon(true);
        return thread;
    });

    @Autowired
    private IGkSourceSiteService sourceSiteService;

    @Autowired
    private IGkGameService gameService;

    @Autowired
    private GkBatchScrapeJobMapper batchScrapeJobMapper;

    @Autowired
    private GkBatchScrapeItemMapper batchScrapeItemMapper;

    @PostConstruct
    public void recoverInterruptedBatchJobs()
    {
        batchScrapeJobMapper.resetRunningJobsToPending("system", "Recovered after service restart.");
    }

    @Override
    public GkBatchScrapePreview previewBatchPage(Long sourceSiteId, String listPageUrl, Integer requestedPageNo)
    {
        GkSourceSite sourceSite = sourceSiteService.selectSourceSiteById(sourceSiteId);
        if (sourceSite == null || !"0".equals(sourceSite.getStatus()))
        {
            throw new ServiceException("采集站点不存在或已停用");
        }

        validateListPageUrl(sourceSite, listPageUrl);
        if ("touchgal".equalsIgnoreCase(sourceSite.getSiteCode()) && (requestedPageNo == null || requestedPageNo < 1))
        {
            requestedPageNo = 1;
        }

        GkBatchScrapePreview preview = new GkBatchScrapePreview();
        preview.setSourceSiteId(sourceSiteId);
        preview.setSiteCode(sourceSite.getSiteCode());
        preview.setSiteName(sourceSite.getSiteName());
        preview.setListPageUrl(listPageUrl);
        preview.setRequestedPageNo(requestedPageNo);

        if ("touchgal".equalsIgnoreCase(sourceSite.getSiteCode()))
        {
            fillTouchgalPreview(preview, sourceSite, listPageUrl, requestedPageNo);
        }
        else
        {
            fillStaticPreview(preview, sourceSite, listPageUrl, requestedPageNo);
        }

        if (preview.getItems() == null || preview.getItems().isEmpty())
        {
            throw new ServiceException("当前列表页没有识别到可采集的游戏详情链接");
        }
        return preview;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createBatchJob(Long sourceSiteId, String listPageUrl, Integer requestedPageNo, String operator)
    {
        GkBatchScrapePreview preview = previewBatchPage(sourceSiteId, listPageUrl, requestedPageNo);

        GkBatchScrapeJob job = new GkBatchScrapeJob();
        job.setSourceSiteId(preview.getSourceSiteId());
        job.setSiteCode(preview.getSiteCode());
        job.setSiteName(preview.getSiteName());
        job.setListPageUrl(preview.getListPageUrl());
        job.setRequestedPageNo(preview.getRequestedPageNo());
        job.setDetectedPageLabel(preview.getDetectedPageLabel());
        job.setJobStatus("pending");
        job.setTotalItems(preview.getItems().size());
        job.setSuccessCount(0);
        job.setFailedCount(0);
        job.setSkippedCount(0);
        job.setCreateBy(operator);
        job.setUpdateBy(operator);
        job.setRemark(preview.getNote());
        batchScrapeJobMapper.insertBatchScrapeJob(job);

        List<GkBatchScrapeItem> items = new ArrayList<GkBatchScrapeItem>();
        for (GkBatchScrapeItem previewItem : preview.getItems())
        {
            GkBatchScrapeItem item = new GkBatchScrapeItem();
            item.setJobId(job.getJobId());
            item.setDetailUrl(previewItem.getDetailUrl());
            item.setItemTitle(previewItem.getItemTitle());
            item.setSortOrder(previewItem.getSortOrder());
            item.setItemStatus("pending");
            item.setCreateBy(operator);
            item.setUpdateBy(operator);
            items.add(item);
        }
        if (!items.isEmpty())
        {
            batchScrapeItemMapper.batchInsertBatchScrapeItem(items);
        }

        if ("touchgal".equalsIgnoreCase(preview.getSiteCode()))
        {
            if (TransactionSynchronizationManager.isSynchronizationActive())
            {
                final Long targetJobId = job.getJobId();
                final String targetOperator = operator;
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization()
                {
                    @Override
                    public void afterCommit()
                    {
                        startBatchJob(targetJobId, targetOperator);
                    }
                });
            }
            else
            {
                startBatchJob(job.getJobId(), operator);
            }
            return job.getJobId();
        }

        if (!"touchgal".equalsIgnoreCase(preview.getSiteCode()))
        {
            if (TransactionSynchronizationManager.isSynchronizationActive())
            {
                final Long targetJobId = job.getJobId();
                final String targetOperator = operator;
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization()
                {
                    @Override
                    public void afterCommit()
                    {
                        startBatchJob(targetJobId, targetOperator);
                    }
                });
            }
            else
            {
                startBatchJob(job.getJobId(), operator);
            }
        }
        else
        {
            job.setRemark("TouchGal 批量执行暂未开放，当前仅支持预览与建任务。");
            job.setUpdateBy(operator);
            batchScrapeJobMapper.updateBatchScrapeJob(job);
        }
        return job.getJobId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> createBatchJobs(Long sourceSiteId, String listPageUrl, Integer startPageNo, Integer endPageNo, String operator)
    {
        int start = startPageNo == null ? 1 : Math.max(1, startPageNo.intValue());
        int end = endPageNo == null ? start : Math.max(start, endPageNo.intValue());
        if (end - start + 1 > 50)
        {
            throw new ServiceException("\u4e00\u6b21\u6700\u591a\u53ef\u521b\u5efa 50 \u9875\u91c7\u96c6\u4efb\u52a1");
        }
        List<Long> jobIds = new ArrayList<Long>();
        for (int pageNo = start; pageNo <= end; pageNo++)
        {
            jobIds.add(createBatchJob(sourceSiteId, listPageUrl, Integer.valueOf(pageNo), operator));
        }
        return jobIds;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> createMultiSiteBatchJobs(List<Long> sourceSiteIds, Integer startPageNo, Integer endPageNo, String operator)
    {
        if (sourceSiteIds == null || sourceSiteIds.isEmpty())
        {
            throw new ServiceException("\u8bf7\u9009\u62e9\u9700\u8981\u540c\u65f6\u91c7\u96c6\u7684\u7ad9\u70b9");
        }
        int siteLimit = Math.min(sourceSiteIds.size(), 8);
        List<Long> jobIds = new ArrayList<Long>();
        for (int i = 0; i < siteLimit; i++)
        {
            Long sourceSiteId = sourceSiteIds.get(i);
            GkSourceSite sourceSite = sourceSiteService.selectSourceSiteById(sourceSiteId);
            if (sourceSite == null || !"0".equals(sourceSite.getStatus()))
            {
                continue;
            }
            jobIds.addAll(createBatchJobs(sourceSiteId, defaultListPageUrl(sourceSite), startPageNo, endPageNo, operator));
        }
        return jobIds;
    }

    @Override
    public void startBatchJob(Long jobId, String operator)
    {
        GkBatchScrapeJob job = batchScrapeJobMapper.selectBatchScrapeJobById(jobId);
        if (job == null)
        {
            throw new ServiceException("批量任务不存在");
        }
        if ("running".equalsIgnoreCase(job.getJobStatus()))
        {
            return;
        }
        if ("deleted".equalsIgnoreCase(job.getJobStatus()))
        {
            throw new ServiceException("The batch scrape job has already been deleted.");
        }
        if ("completed".equalsIgnoreCase(job.getJobStatus()))
        {
            throw new ServiceException("The batch scrape job has already completed.");
        }

        job.setSuccessCount(defaultInt(job.getSuccessCount()));
        job.setFailedCount(defaultInt(job.getFailedCount()));
        job.setSkippedCount(defaultInt(job.getSkippedCount()));
        if (batchScrapeJobMapper.claimBatchJobForStart(jobId, operator, "任务已启动，正在批量采集。") <= 0)
        {
            return;
        }

        BATCH_EXECUTOR.submit(() -> processBatchJob(jobId, operator));
    }

    @Override
    public void deleteBatchJob(Long jobId, String operator)
    {
        GkBatchScrapeJob job = batchScrapeJobMapper.selectBatchScrapeJobById(jobId);
        if (job == null)
        {
            throw new ServiceException("Batch scrape job does not exist.");
        }

        batchScrapeJobMapper.updateJobStatus(jobId, "deleted", operator, "Deleted by user.");
        batchScrapeItemMapper.cancelActiveItemsByJobId(jobId, operator, "Cancelled by user.");
    }

    @Override
    public GkBatchScrapeJob selectBatchJobById(Long jobId)
    {
        return batchScrapeJobMapper.selectBatchScrapeJobById(jobId);
    }

    @Override
    public List<GkBatchScrapeJob> selectRecentBatchJobs(int limit)
    {
        return batchScrapeJobMapper.selectRecentBatchScrapeJobs(limit <= 0 ? 20 : limit);
    }

    @Override
    public List<GkBatchScrapeItem> selectBatchItemsByJobId(Long jobId)
    {
        return batchScrapeItemMapper.selectBatchScrapeItemsByJobId(jobId);
    }

    private void processBatchJob(Long jobId, String operator)
    {
        GkBatchScrapeJob job = batchScrapeJobMapper.selectBatchScrapeJobById(jobId);
        if (job == null)
        {
            return;
        }

        try
        {
            List<GkBatchScrapeItem> items = batchScrapeItemMapper.selectBatchScrapeItemsByJobId(jobId);
            int success = 0;
            int failed = 0;
            int skipped = 0;

            for (GkBatchScrapeItem item : items)
            {
                job = batchScrapeJobMapper.selectBatchScrapeJobById(jobId);
                if (job == null || "deleted".equalsIgnoreCase(job.getJobStatus()))
                {
                    return;
                }

                if (!"pending".equalsIgnoreCase(item.getItemStatus()) && !"failed".equalsIgnoreCase(item.getItemStatus()))
                {
                    if ("success".equalsIgnoreCase(item.getItemStatus()))
                    {
                        success++;
                    }
                    else if ("skipped".equalsIgnoreCase(item.getItemStatus()))
                    {
                        skipped++;
                    }
                    continue;
                }

                if (batchScrapeItemMapper.claimBatchScrapeItem(item.getItemId(), operator) <= 0)
                {
                    continue;
                }

                try
                {
                    GkGame existingGame = gameService.selectGameBySourceUrl(item.getDetailUrl());
                    if (existingGame != null)
                    {
                        job = batchScrapeJobMapper.selectBatchScrapeJobById(jobId);
                    if (job == null || "deleted".equalsIgnoreCase(job.getJobStatus()))
                    {
                        return;
                    }
                        int updated = batchScrapeItemMapper.updateBatchScrapeItemStatusIfRunning(item.getItemId(), "skipped",
                            existingGame.getGameId(), "已存在相同来源链接的游戏", operator);
                        if (updated > 0)
                        {
                            gameService.sanitizeGameScreenshots(existingGame.getGameId(), operator);
                            skipped++;
                        }
                }
                else
                {
                        GkGame game = new GkGame();
                        game.setSourceSiteId(job.getSourceSiteId());
                        game.setSourceType("site_scrape");
                        game.setSourceUrl(item.getDetailUrl());
                        game.setSourceKeyword(item.getItemTitle());
                        game.setCreateBy(operator);
                        game.setUpdateBy(operator);
                        int rows = gameService.insertSiteScrapedGame(game, operator);
                        if (rows > 0 && game.getGameId() != null)
                        {
                            job = batchScrapeJobMapper.selectBatchScrapeJobById(jobId);
                            if (job == null || "deleted".equalsIgnoreCase(job.getJobStatus()))
                            {
                                return;
                            }
                            int updated = batchScrapeItemMapper.updateBatchScrapeItemStatusIfRunning(item.getItemId(), "success",
                                game.getGameId(), null, operator);
                            if (updated > 0)
                            {
                                success++;
                            }
                        }
                        else
                        {
                            job = batchScrapeJobMapper.selectBatchScrapeJobById(jobId);
                            if (job == null || "deleted".equalsIgnoreCase(job.getJobStatus()))
                            {
                                return;
                            }
                            int updated = batchScrapeItemMapper.updateBatchScrapeItemStatusIfRunning(item.getItemId(), "failed",
                                null, "采集完成但未成功入库", operator);
                            if (updated > 0)
                            {
                                failed++;
                            }
                        }
                    }
                }
                catch (Exception ex)
                {
                    job = batchScrapeJobMapper.selectBatchScrapeJobById(jobId);
                    if (job == null || "deleted".equalsIgnoreCase(job.getJobStatus()))
                    {
                        return;
                    }
                    int updated = batchScrapeItemMapper.updateBatchScrapeItemStatusIfRunning(item.getItemId(), "failed",
                        null, trimError(ex.getMessage()), operator);
                    if (updated > 0)
                    {
                        failed++;
                    }
                }

                job = batchScrapeJobMapper.selectBatchScrapeJobById(jobId);
                if (job == null || "deleted".equalsIgnoreCase(job.getJobStatus()))
                {
                    return;
                }
                batchScrapeJobMapper.updateJobProgressIfRunning(jobId, success, failed, skipped, operator, "任务执行中");
            }

            job = batchScrapeJobMapper.selectBatchScrapeJobById(jobId);
            if (job == null || "deleted".equalsIgnoreCase(job.getJobStatus()))
            {
                return;
            }
            batchScrapeJobMapper.completeBatchJobIfRunning(jobId, success, failed, skipped, operator, "任务执行完成");
        }
        catch (Exception ex)
        {
            batchScrapeJobMapper.failBatchJobIfActive(jobId, operator, trimError(ex.getMessage()));
        }
    }

    private void fillStaticPreview(GkBatchScrapePreview preview, GkSourceSite sourceSite, String listPageUrl,
        Integer requestedPageNo)
    {
        String effectiveUrl = buildStaticListPageUrl(sourceSite, listPageUrl, requestedPageNo);
        preview.setListPageUrl(effectiveUrl);
        String html = fetchHtml(effectiveUrl, sourceSite.getBaseUrl(), 8000, 10000);
        if (StringUtils.isBlank(html))
        {
            html = fetchHtmlWithCurl(effectiveUrl, 10);
        }
        if (StringUtils.isBlank(html))
        {
            throw new ServiceException("列表页抓取失败，请检查链接是否可访问");
        }
        List<GkBatchScrapeItem> items = extractDetailItems(sourceSite.getSiteCode(), effectiveUrl, html);
        if (items.isEmpty() && shouldUseBrowserFallback(sourceSite.getSiteCode(), html))
        {
            JSONObject snapshot = captureStaticListPage(sourceSite.getSiteCode(), effectiveUrl);
            if (snapshot != null)
            {
                preview.setDetectedPageLabel(firstNonBlank(snapshot.getString("pageLabel"),
                    requestedPageNo == null ? null : String.valueOf(requestedPageNo)));
                items = buildStaticItemsFromSnapshot(sourceSite.getSiteCode(), snapshot);
            }
        }
        if (StringUtils.isBlank(preview.getDetectedPageLabel()))
        {
            preview.setDetectedPageLabel(firstNonBlank(extractPageLabel(html),
                requestedPageNo == null ? null : String.valueOf(requestedPageNo)));
        }
        preview.setItems(items);
        preview.setNote("当前为单页批量采集预览，创建任务后会自动开始处理。");
    }

    private void fillTouchgalPreview(GkBatchScrapePreview preview, GkSourceSite sourceSite, String listPageUrl,
        Integer requestedPageNo)
    {
        int targetPageNo = requestedPageNo == null ? 1 : requestedPageNo.intValue();
        String html = fetchTouchgalListHtml(listPageUrl);
        List<GkBatchScrapeItem> firstPageItems = StringUtils.isNotBlank(html)
            ? extractTouchgalDetailItemsFromHtml(listPageUrl, html)
            : new ArrayList<GkBatchScrapeItem>();
        if (!firstPageItems.isEmpty() && targetPageNo <= 1)
        {
            preview.setDetectedPageLabel("1");
            preview.setItems(firstPageItems);
            preview.setNote("TouchGal fetch-first preview mode is active.");
            return;
        }
        if (StringUtils.isNotBlank(html) && targetPageNo <= 1)
        {
            List<GkBatchScrapeItem> directItems = extractTouchgalDetailItemsFromHtml(listPageUrl, html);
            if (!directItems.isEmpty())
            {
                preview.setDetectedPageLabel("1");
                preview.setItems(directItems);
                preview.setNote("TouchGal 当前优先走结构化列表数据提取；更深页数将继续切到更稳的数据请求方式。");
                return;
            }
        }
        JSONObject snapshot = fetchTouchgalPageData(listPageUrl, targetPageNo);
        if (snapshot == null)
        {
            snapshot = captureTouchgalListPage(listPageUrl, targetPageNo);
        }
        if (snapshot == null)
        {
            throw new ServiceException("TouchGal 列表页浏览器采集失败");
        }

        Integer currentPageNo = snapshot.getInteger("currentPage");
        if (currentPageNo != null && currentPageNo.intValue() != targetPageNo)
        {
            throw new ServiceException("TouchGal did not jump to the requested page. Current page: " + currentPageNo);
        }

        preview.setDetectedPageLabel(firstNonBlank(snapshot.getString("pageLabel"),
            currentPageNo == null ? null : String.valueOf(currentPageNo), String.valueOf(targetPageNo)));

        List<GkBatchScrapeItem> items = new ArrayList<GkBatchScrapeItem>();
        JSONArray urls = snapshot.getJSONArray("detailUrls");
        JSONArray titles = snapshot.getJSONArray("titles");
        if (urls != null)
        {
            Set<String> dedupe = new LinkedHashSet<String>();
            int sort = 0;
            for (int i = 0; i < urls.size(); i++)
            {
                String url = StringUtils.trimToNull(urls.getString(i));
                if (!isLikelyDetailUrl(sourceSite.getSiteCode(), url) || !dedupe.add(url))
                {
                    continue;
                }
                GkBatchScrapeItem item = new GkBatchScrapeItem();
                item.setDetailUrl(url);
                if (titles != null && i < titles.size())
                {
                    item.setItemTitle(StringUtils.trimToNull(titles.getString(i)));
                }
                item.setSortOrder(sort++);
                items.add(item);
            }
        }

        preview.setItems(items);
        preview.setNote("TouchGal preview now uses page data extraction for the requested page.");
    }

    private JSONObject fetchTouchgalPageData(String listPageUrl, int requestedPageNo)
    {
        try
        {
            int targetPageNo = Math.max(1, requestedPageNo);
            String apiUrl = buildTouchgalApiUrl(targetPageNo);
            String json = fetchJson(apiUrl, listPageUrl, 12000, 12000);
            if (StringUtils.isBlank(json))
            {
                return null;
            }
            JSONObject payload = JSON.parseObject(json);
            JSONArray galgames = payload == null ? null : payload.getJSONArray("galgames");
            if (galgames == null || galgames.isEmpty())
            {
                return null;
            }

            JSONArray detailUrls = new JSONArray();
            JSONArray titles = new JSONArray();
            Set<String> dedupe = new LinkedHashSet<String>();
            for (int i = 0; i < galgames.size(); i++)
            {
                JSONObject item = galgames.getJSONObject(i);
                if (item == null)
                {
                    continue;
                }
                String uniqueId = StringUtils.trimToNull(item.getString("uniqueId"));
                if (StringUtils.isBlank(uniqueId))
                {
                    continue;
                }
                String detailUrl = normalizeUrl(listPageUrl, "/" + uniqueId);
                if (!isLikelyDetailUrl("touchgal", detailUrl) || !dedupe.add(detailUrl))
                {
                    continue;
                }
                detailUrls.add(detailUrl);
                titles.add(StringUtils.trimToEmpty(item.getString("name")));
            }

            if (detailUrls.isEmpty())
            {
                return null;
            }

            JSONObject result = new JSONObject();
            result.put("ok", true);
            result.put("currentPage", targetPageNo);
            result.put("pageLabel", targetPageNo);
            result.put("detailUrls", detailUrls);
            result.put("titles", titles);
            result.put("total", payload.getInteger("total"));
            return result;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private String buildTouchgalApiUrl(int requestedPageNo)
    {
        StringBuilder builder = new StringBuilder(TOUCHGAL_BASE_URL + "/api/galgame");
        builder.append("?selectedType=all");
        builder.append("&selectedLanguage=all");
        builder.append("&selectedPlatform=all");
        builder.append("&sortField=resource_update_time");
        builder.append("&sortOrder=desc");
        builder.append("&page=").append(requestedPageNo);
        builder.append("&limit=24");
        builder.append("&yearString=%5B%22all%22%5D");
        builder.append("&monthString=%5B%22all%22%5D");
        builder.append("&minRatingCount=0");
        return builder.toString();
    }

    private String buildTouchgalFetchScript(int requestedPageNo)
    {
        String script = "(async()=>{"
            + "const target=" + requestedPageNo + ";"
            + "const endpoint=new URL('/api/galgame', location.origin).toString();"
            + "const payload={selectedType:'all',selectedLanguage:'all',selectedPlatform:'all',sortField:'resource_update_time',sortOrder:'desc',page:target,limit:24,yearString:JSON.stringify(['all']),monthString:JSON.stringify(['all']),minRatingCount:0};"
            + "const encode=(value)=>'TGJSON:' + btoa(unescape(encodeURIComponent(JSON.stringify(value)))) + ':TGEND';"
            + "const normalizeUrl=(value)=>{ try { return new URL(value, location.origin).toString(); } catch (error) { return null; } };"
            + "const isDetailUrl=(value)=>{ if (!value) return false; try { return /^\\/(?=[0-9a-z]{0,7}\\d)[0-9a-z]{8}\\/?$/i.test(new URL(value, location.origin).pathname); } catch (error) { return false; } };"
            + "const parsePayload=(body,source)=>{"
            + "  let galgames=[]; let total=0;"
            + "  if (body && typeof body === 'object' && !Array.isArray(body)) {"
            + "    if (Array.isArray(body.galgames)) { galgames=body.galgames; total=Number(body.total||0); }"
            + "    else if (body.data && Array.isArray(body.data.galgames)) { galgames=body.data.galgames; total=Number(body.data.total||0); }"
            + "  }"
            + "  if ((!galgames || !galgames.length) && typeof body === 'string') {"
            + "    const match=body.match(/initialGalgames\\\\\":\\[(.*?)\\],\\\\\"initialTotal\\\\\":/s);"
            + "    if (match && match[1]) {"
            + "      try { galgames=JSON.parse('[' + match[1] + ']'); } catch (error) {}"
            + "    }"
            + "    const totalMatch=body.match(/initialTotal\\\\\":(\\d+)/);"
            + "    if (totalMatch) { total=Number(totalMatch[1]||0); }"
            + "  }"
            + "  if (!Array.isArray(galgames) || !galgames.length) return null;"
            + "  const seen=new Set();"
            + "  const detailUrls=[];"
            + "  const titles=[];"
            + "  for (const item of galgames) {"
            + "    const uniqueId=(item && item.uniqueId ? String(item.uniqueId).trim() : '');"
            + "    if (!uniqueId) continue;"
            + "    const detailUrl=normalizeUrl('/' + uniqueId);"
            + "    if (!isDetailUrl(detailUrl) || seen.has(detailUrl)) continue;"
            + "    seen.add(detailUrl);"
            + "    detailUrls.push(detailUrl);"
            + "    titles.push(item && item.name ? String(item.name).trim() : '');"
            + "  }"
            + "  if (!detailUrls.length) return null;"
            + "  return {ok:true,currentPage:target,pageLabel:String(target),detailUrls,titles,total,source};"
            + "};"
            + "const attempts=[];"
            + "const tryWebpackModule=async()=>{"
            + "  try {"
            + "    let req=null;"
            + "    if (self.webpackChunk_N_E && typeof self.webpackChunk_N_E.push === 'function') {"
            + "      self.webpackChunk_N_E.push([[Symbol('gk-touchgal')],{},function(__webpack_require__){ req=__webpack_require__; }]);"
            + "    }"
            + "    if (!req) return null;"
            + "    const mod=req(8359);"
            + "    if (!mod || typeof mod.nH !== 'function') return null;"
            + "    const body=await mod.nH('/galgame', payload);"
            + "    attempts.push({method:'webpack-module',ok:true});"
            + "    return parsePayload(body,'webpack-module');"
            + "  } catch (error) {"
            + "    attempts.push({method:'webpack-module',error:String(error)});"
            + "  }"
            + "  return null;"
            + "};"
            + "const tryRequest=async(method,headers,body,url)=>{"
            + "  try {"
            + "    const response=await fetch(url || endpoint,{method,credentials:'include',headers,body});"
            + "    const text=await response.text();"
            + "    attempts.push({method,status:response.status,url:url||endpoint,length:text.length});"
            + "    let parsed=null;"
            + "    try { parsed=JSON.parse(text); } catch (error) { parsed=text; }"
            + "    const result=parsePayload(parsed,method.toLowerCase());"
            + "    if (result) return result;"
            + "  } catch (error) {"
            + "    attempts.push({method,error:String(error)});"
            + "  }"
            + "  return null;"
            + "};"
            + "let result=await tryWebpackModule();"
            + "if (result) return encode(result);"
            + "result=await tryRequest('POST',{'content-type':'application/json','accept':'application/json, text/plain, */*'},JSON.stringify(payload));"
            + "if (result) return encode(result);"
            + "const formBody=new URLSearchParams(payload).toString();"
            + "result=await tryRequest('POST',{'content-type':'application/x-www-form-urlencoded; charset=UTF-8','accept':'application/json, text/plain, */*'},formBody);"
            + "if (result) return encode(result);"
            + "const getUrl=new URL(endpoint);"
            + "Object.entries(payload).forEach(([key,value])=>getUrl.searchParams.set(key,String(value)));"
            + "result=await tryRequest('GET',{'accept':'application/json, text/plain, */*'},undefined,getUrl.toString());"
            + "if (result) return encode(result);"
            + "return encode({ok:false,attempts});"
            + "})()";
        return wrapPlaywrightEvalScript(script);
    }

    private String wrapPlaywrightEvalScript(String script)
    {
        String encoded = Base64.getEncoder().encodeToString(StringUtils.defaultString(script).getBytes(StandardCharsets.UTF_8));
        return "eval(new TextDecoder().decode(Uint8Array.from(atob('" + encoded + "'),c=>c.charCodeAt(0))))";
    }

    private String buildTouchgalPagedUrl(String listPageUrl, int requestedPageNo)
    {
        try
        {
            URL base = new URL(listPageUrl);
            StringBuilder builder = new StringBuilder();
            builder.append(base.getProtocol()).append("://").append(base.getAuthority()).append(base.getPath());
            String query = base.getQuery();
            if (StringUtils.isNotBlank(query))
            {
                String sanitized = query.replaceAll("(^|&)page=\\d+(&|$)", "$1").replaceAll("&&+", "&")
                    .replaceAll("^&|&$", "");
                if (StringUtils.isNotBlank(sanitized))
                {
                    builder.append('?').append(sanitized).append('&');
                }
                else
                {
                    builder.append('?');
                }
            }
            else
            {
                builder.append('?');
            }
            builder.append("page=").append(requestedPageNo);
            return builder.toString();
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private boolean sameBatchItems(List<GkBatchScrapeItem> left, List<GkBatchScrapeItem> right)
    {
        if (left == null || right == null || left.isEmpty() || right.isEmpty() || left.size() != right.size())
        {
            return false;
        }
        for (int i = 0; i < left.size(); i++)
        {
            if (!StringUtils.equals(left.get(i).getDetailUrl(), right.get(i).getDetailUrl()))
            {
                return false;
            }
        }
        return true;
    }

    private String fetchTouchgalListHtml(String listPageUrl)
    {
        String html = fetchHtml(listPageUrl, null, 12000, 12000);
        if (StringUtils.contains(html, "initialGalgames\\\":"))
        {
            return html;
        }
        String curlHtml = fetchHtmlWithCurl(listPageUrl, 12);
        if (StringUtils.contains(curlHtml, "initialGalgames\\\":"))
        {
            return curlHtml;
        }
        return StringUtils.defaultIfBlank(curlHtml, html);
    }

    private List<GkBatchScrapeItem> extractTouchgalDetailItemsFromHtml(String listPageUrl, String html)
    {
        List<GkBatchScrapeItem> items = new ArrayList<GkBatchScrapeItem>();
        if (StringUtils.isBlank(html))
        {
            return items;
        }

        String arrayText = extractTouchgalGalgamesArray(html);
        if (StringUtils.isBlank(arrayText))
        {
            return items;
        }

        try
        {
            JSONArray array = JSON.parseArray(arrayText);
            Set<String> dedupe = new LinkedHashSet<String>();
            int sort = 0;
            for (int i = 0; i < array.size(); i++)
            {
                JSONObject object = array.getJSONObject(i);
                if (object == null)
                {
                    continue;
                }
                String uniqueId = StringUtils.trimToNull(object.getString("uniqueId"));
                if (StringUtils.isBlank(uniqueId))
                {
                    continue;
                }
                String detailUrl = normalizeUrl(listPageUrl, "/" + uniqueId);
                if (!isLikelyDetailUrl("touchgal", detailUrl) || !dedupe.add(detailUrl))
                {
                    continue;
                }

                GkBatchScrapeItem item = new GkBatchScrapeItem();
                item.setDetailUrl(detailUrl);
                item.setItemTitle(StringUtils.trimToNull(object.getString("name")));
                item.setSortOrder(sort++);
                items.add(item);
            }
        }
        catch (Exception ignore)
        {
            return new ArrayList<GkBatchScrapeItem>();
        }
        return items;
    }

    private String extractTouchgalGalgamesArray(String html)
    {
        if (StringUtils.isBlank(html))
        {
            return null;
        }
        String[] markers = new String[] { "initialGalgames\\\":[", "initialGalgames\":[" };
        for (String marker : markers)
        {
            int markerIndex = html.indexOf(marker);
            if (markerIndex < 0)
            {
                continue;
            }
            int start = html.indexOf('[', markerIndex);
            if (start < 0)
            {
                continue;
            }
            int depth = 0;
            boolean inString = false;
            boolean escaping = false;
            for (int i = start; i < html.length(); i++)
            {
                char current = html.charAt(i);
                if (escaping)
                {
                    escaping = false;
                    continue;
                }
                if (current == '\\')
                {
                    escaping = true;
                    continue;
                }
                if (current == '"')
                {
                    inString = !inString;
                    continue;
                }
                if (inString)
                {
                    continue;
                }
                if (current == '[')
                {
                    depth++;
                }
                else if (current == ']')
                {
                    depth--;
                    if (depth == 0)
                    {
                        return html.substring(start, i + 1);
                    }
                }
            }
        }
        return null;
    }

    private List<GkBatchScrapeItem> extractDetailItems(String siteCode, String pageUrl, String html)
    {
        Map<String, String> ordered = new LinkedHashMap<String, String>();
        String sourceHtml = StringUtils.defaultString(html);
        if ("vigame".equalsIgnoreCase(siteCode) || "ycyshe".equalsIgnoreCase(siteCode) || "steambk".equalsIgnoreCase(siteCode))
        {
            StringBuilder cards = new StringBuilder();
            Matcher cardMatcher = POST_ITEM_PATTERN.matcher(sourceHtml);
            while (cardMatcher.find())
            {
                cards.append(cardMatcher.group()).append('\n');
            }
            Matcher articleMatcher = ARTICLE_CARD_PATTERN.matcher(sourceHtml);
            while (articleMatcher.find())
            {
                cards.append(articleMatcher.group()).append('\n');
            }
            if (cards.length() > 0)
            {
                sourceHtml = cards.toString();
            }
        }
        Matcher matcher = LINK_PATTERN.matcher(sourceHtml);
        while (matcher.find())
        {
            String href = normalizeUrl(pageUrl, matcher.group(2));
            if (!isLikelyDetailUrl(siteCode, href))
            {
                continue;
            }
            String title = extractAnchorTitle(matcher.group(1) + " " + matcher.group(3), matcher.group(4));
            if (!ordered.containsKey(href))
            {
                ordered.put(href, StringUtils.trimToNull(title));
            }
            else if (StringUtils.isBlank(ordered.get(href)) && StringUtils.isNotBlank(title))
            {
                ordered.put(href, StringUtils.trimToNull(title));
            }
        }

        List<GkBatchScrapeItem> items = new ArrayList<GkBatchScrapeItem>();
        int sort = 0;
        for (Map.Entry<String, String> entry : ordered.entrySet())
        {
            GkBatchScrapeItem item = new GkBatchScrapeItem();
            item.setDetailUrl(entry.getKey());
            item.setItemTitle(entry.getValue());
            item.setSortOrder(sort++);
            items.add(item);
        }
        return items;
    }

    private String buildStaticListPageUrl(GkSourceSite sourceSite, String listPageUrl, Integer requestedPageNo)
    {
        int pageNo = requestedPageNo == null ? 1 : Math.max(1, requestedPageNo.intValue());
        String siteCode = StringUtils.defaultString(sourceSite.getSiteCode()).toLowerCase();
        String baseUrl = StringUtils.removeEnd(StringUtils.defaultIfBlank(sourceSite.getBaseUrl(), listPageUrl), "/");
        if (pageNo <= 1)
        {
            return StringUtils.defaultIfBlank(listPageUrl, defaultListPageUrl(sourceSite));
        }
        if ("vigame".equals(siteCode))
        {
            return baseUrl + "/game/page/" + pageNo;
        }
        if ("steambk".equals(siteCode))
        {
            return baseUrl + "/pcgame/page/" + pageNo + "?o=update";
        }
        if ("ycyshe".equals(siteCode))
        {
            return baseUrl + "/pcgame/page/" + pageNo;
        }
        return listPageUrl;
    }

    private String defaultListPageUrl(GkSourceSite sourceSite)
    {
        String siteCode = StringUtils.defaultString(sourceSite.getSiteCode()).toLowerCase();
        String baseUrl = StringUtils.removeEnd(StringUtils.defaultString(sourceSite.getBaseUrl()), "/");
        if (StringUtils.isBlank(baseUrl))
        {
            return "";
        }
        if ("vigame".equals(siteCode))
        {
            return baseUrl + "/game";
        }
        if ("touchgal".equals(siteCode))
        {
            return baseUrl + "/galgame";
        }
        if ("steambk".equals(siteCode))
        {
            return baseUrl + "/pcgame?o=update";
        }
        if ("ycyshe".equals(siteCode))
        {
            return baseUrl + "/pcgame";
        }
        return baseUrl + "/";
    }

    private boolean shouldUseBrowserFallback(String siteCode, String html)
    {
        String content = StringUtils.defaultString(html);
        if ("steambk".equalsIgnoreCase(siteCode) && (content.length() < 300 || content.contains("/_guard/auto.js")))
        {
            return true;
        }
        return false;
    }

    private List<GkBatchScrapeItem> buildStaticItemsFromSnapshot(String siteCode, JSONObject snapshot)
    {
        List<GkBatchScrapeItem> items = new ArrayList<GkBatchScrapeItem>();
        if (snapshot == null)
        {
            return items;
        }
        JSONArray urls = snapshot.getJSONArray("detailUrls");
        JSONArray titles = snapshot.getJSONArray("titles");
        Set<String> dedupe = new LinkedHashSet<String>();
        if (urls == null)
        {
            return items;
        }
        for (int i = 0; i < urls.size(); i++)
        {
            String url = StringUtils.trimToNull(urls.getString(i));
            if (!isLikelyDetailUrl(siteCode, url) || !dedupe.add(url))
            {
                continue;
            }
            GkBatchScrapeItem item = new GkBatchScrapeItem();
            item.setDetailUrl(url);
            item.setItemTitle(titles != null && i < titles.size() ? normalizeItemTitle(titles.getString(i)) : null);
            item.setSortOrder(items.size());
            items.add(item);
        }
        return items;
    }

    private String extractAnchorTitle(String attributes, String anchorHtml)
    {
        String title = stripHtml(anchorHtml);
        if (StringUtils.isBlank(title) || title.matches("^\\d+$"))
        {
            Matcher imgMatcher = IMG_ALT_PATTERN.matcher(StringUtils.defaultString(anchorHtml));
            if (imgMatcher.find())
            {
                title = imgMatcher.group(1);
            }
        }
        if (StringUtils.isBlank(title) || title.matches("^\\d+$"))
        {
            Matcher attrMatcher = ATTR_TITLE_PATTERN.matcher(StringUtils.defaultString(attributes));
            if (attrMatcher.find())
            {
                title = attrMatcher.group(1);
            }
        }
        return normalizeItemTitle(title);
    }

    private String normalizeItemTitle(String title)
    {
        String value = StringUtils.trimToEmpty(stripHtml(title)
            .replace("&nbsp;", " ")
            .replace("&#8211;", "-")
            .replace("&amp;", "&"));
        value = value.replaceAll("\\s+", " ").trim();
        if (StringUtils.isBlank(value) || value.matches("^\\d+$"))
        {
            return null;
        }
        return value.length() > 160 ? value.substring(0, 160) : value;
    }

    private void validateListPageUrl(GkSourceSite sourceSite, String listPageUrl)
    {
        if (StringUtils.isBlank(listPageUrl))
        {
            throw new ServiceException("请填写列表页链接");
        }
        if (StringUtils.isBlank(sourceSite.getBaseUrl()))
        {
            return;
        }
        try
        {
            URL source = new URL(sourceSite.getBaseUrl());
            URL list = new URL(listPageUrl);
            if (!StringUtils.equalsIgnoreCase(source.getHost(), list.getHost()))
            {
                throw new ServiceException("列表页链接与所选采集站点不匹配");
            }
        }
        catch (MalformedURLException e)
        {
            throw new ServiceException("列表页链接格式不正确");
        }
    }

    private boolean isLikelyDetailUrl(String siteCode, String url)
    {
        if (StringUtils.isBlank(url))
        {
            return false;
        }
        try
        {
            String path = new URL(url).getPath().toLowerCase();
            if ("touchgal".equalsIgnoreCase(siteCode))
            {
                return TOUCHGAL_ID_PATH.matcher(path).matches();
            }
            if ("steambk".equalsIgnoreCase(siteCode))
            {
                return (path.contains("/game/") || path.matches("/\\d+\\.html") || path.matches("/[a-z0-9-]+\\.html"))
                    && !path.contains("/page/") && !path.contains("/category/") && !path.contains("/tag/");
            }
            if ("vigame".equalsIgnoreCase(siteCode))
            {
                return path.contains("/archives/") || path.matches("/\\d+\\.html");
            }
            if ("ycyshe".equalsIgnoreCase(siteCode))
            {
                return (path.contains("/archives/") || path.matches("/\\d+\\.html"))
                    && !path.equals("/") && !path.contains("/pcgame") && !path.contains("/page/")
                    && !path.contains("/category/") && !path.contains("/tag/");
            }
            return path.length() > 1 && !"/".equals(path);
        }
        catch (Exception e)
        {
            return false;
        }
    }

    private String fetchHtml(String targetUrl, String referer, int connectTimeoutMillis, int readTimeoutMillis)
    {
        try
        {
            HttpURLConnection connection = (HttpURLConnection) new URL(targetUrl).openConnection();
            connection.setConnectTimeout(connectTimeoutMillis);
            connection.setReadTimeout(readTimeoutMillis);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36");
            connection.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            if (StringUtils.isNotBlank(referer))
            {
                connection.setRequestProperty("Referer", referer);
            }
            try (InputStream inputStream = connection.getInputStream();
                ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
            {
                byte[] buffer = new byte[4096];
                int length;
                while ((length = inputStream.read(buffer)) != -1)
                {
                    outputStream.write(buffer, 0, length);
                }
                return new String(outputStream.toByteArray(), StandardCharsets.UTF_8);
            }
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private String fetchJson(String targetUrl, String referer, int connectTimeoutMillis, int readTimeoutMillis)
    {
        try
        {
            HttpURLConnection connection = (HttpURLConnection) new URL(targetUrl).openConnection();
            connection.setConnectTimeout(connectTimeoutMillis);
            connection.setReadTimeout(readTimeoutMillis);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36");
            connection.setRequestProperty("Accept", "application/json, text/plain, */*");
            if (StringUtils.isNotBlank(referer))
            {
                connection.setRequestProperty("Referer", referer);
            }
            try (InputStream inputStream = connection.getInputStream();
                ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
            {
                byte[] buffer = new byte[4096];
                int length;
                while ((length = inputStream.read(buffer)) != -1)
                {
                    outputStream.write(buffer, 0, length);
                }
                return new String(outputStream.toByteArray(), StandardCharsets.UTF_8);
            }
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private JSONObject captureTouchgalListPage(String listPageUrl, int requestedPageNo)
    {
        String session = "gk-touchgal-list";
        boolean keepSession = false;
        try
        {
            JSONObject fetchedSnapshot = captureTouchgalListPageFromApi(session, Math.max(1, requestedPageNo));
            if (fetchedSnapshot != null)
            {
                keepSession = true;
                return fetchedSnapshot;
            }
            String targetUrl = StringUtils.defaultIfBlank(buildTouchgalPagedUrl(listPageUrl, Math.max(1, requestedPageNo)), listPageUrl);
            String openOutput = runPlaywrightCommand(session, "open", targetUrl);
            Thread.sleep(900L);
            fetchedSnapshot = captureTouchgalListPageFromApi(session, Math.max(1, requestedPageNo));
            if (fetchedSnapshot != null)
            {
                keepSession = true;
                return fetchedSnapshot;
            }
            for (int page = 1; page < Math.max(1, requestedPageNo); page++)
            {
                String nextRef = extractTouchgalNextPageRef(readPlaywrightSnapshotText(openOutput));
                if (StringUtils.isBlank(nextRef))
                {
                    break;
                }
                openOutput = runPlaywrightCommand(session, "click", nextRef);
                Thread.sleep(1200L);
            }
            JSONObject clickedSnapshot = captureTouchgalSnapshotByClickingRefs(session, listPageUrl,
                Math.max(1, requestedPageNo), openOutput);
            if (clickedSnapshot != null)
            {
                return clickedSnapshot;
            }
            if (requestedPageNo < 0)
            {
                String fetchOutput = runPlaywrightCommand(session, "eval", buildTouchgalFetchScript(Math.max(1, requestedPageNo)));
                String fetchJson = normalizeCliJson(fetchOutput);
                if (StringUtils.isNotBlank(fetchJson))
                {
                    try
                    {
                        JSONObject fetched = JSON.parseObject(fetchJson);
                        if (fetched != null && fetched.getBooleanValue("ok"))
                        {
                            return fetched;
                        }
                    }
                    catch (Exception ignore)
                    {
                        System.out.println("[gk-touchgal] fetch json parse skipped: " + previewText(fetchJson));
                    }
                }
            }
            String script = buildTouchgalListScript(Math.max(1, requestedPageNo));
            String output;
            try
            {
                output = runPlaywrightCommand(session, "eval", script);
            }
            catch (ServiceException ex)
            {
                if (!StringUtils.containsIgnoreCase(ex.getMessage(), "not open"))
                {
                    throw ex;
                }
                Thread.sleep(1500L);
                output = runPlaywrightCommand(session, "eval", script);
            }
            String json = normalizeCliJson(output);
            if (StringUtils.isBlank(json))
            {
                System.out.println("[gk-touchgal] browser snapshot empty output");
                return null;
            }
            try
            {
                return JSON.parseObject(json);
            }
            catch (Exception parseException)
            {
                System.out.println("[gk-touchgal] dom json parse failed: " + parseException.getMessage()
                    + " json=" + previewText(json));
                throw parseException;
            }
        }
        catch (Exception e)
        {
            System.out.println("[gk-touchgal] browser snapshot exception: " + e.getMessage());
            return null;
        }
        finally
        {
            if (!keepSession)
            {
                try
                {
                    runPlaywrightCommand(session, "close");
                }
                catch (Exception ignore)
                {
                }
            }
        }
    }

    private JSONObject captureTouchgalListPageFromApi(String session, int requestedPageNo)
    {
        try
        {
            String fetchOutput = runPlaywrightCommand(session, "eval", buildTouchgalFetchScript(Math.max(1, requestedPageNo)));
            String fetchJson = normalizeCliJson(fetchOutput);
            if (StringUtils.isBlank(fetchJson))
            {
                return null;
            }
            JSONObject fetched = JSON.parseObject(fetchJson);
            if (fetched != null && fetched.getBooleanValue("ok"))
            {
                return fetched;
            }
        }
        catch (Exception ignore)
        {
            return null;
        }
        return null;
    }

    private JSONObject captureTouchgalSnapshotByClickingRefs(String session, String listPageUrl, int requestedPageNo,
        String openOutput)
    {
        try
        {
            List<String[]> cards = extractTouchgalCardRefs(openOutput);
            if (cards.isEmpty())
            {
                return null;
            }
            List<String> detailUrls = new ArrayList<String>();
            List<String> titles = new ArrayList<String>();
            Set<String> dedupe = new LinkedHashSet<String>();
            Pattern detailUrlPattern = Pattern.compile("https://www\\.touchgal\\.ink/(?=[0-9a-z]{0,7}\\d)[0-9a-z]{8}",
                Pattern.CASE_INSENSITIVE);
            for (String[] card : cards)
            {
                String output = runPlaywrightCommand(session, "click", card[0]);
                String combinedOutput = StringUtils.defaultString(output);
                combinedOutput += "\n" + readTouchgalOpenTabUrls(session);
                Matcher matcher = detailUrlPattern.matcher(combinedOutput);
                while (matcher.find())
                {
                    String detailUrl = matcher.group();
                    if (dedupe.add(detailUrl))
                    {
                        detailUrls.add(detailUrl);
                        titles.add(card[1]);
                        break;
                    }
                }
                if (detailUrls.size() >= 24)
                {
                    break;
                }
            }
            if (detailUrls.isEmpty())
            {
                return null;
            }
            JSONObject result = new JSONObject();
            result.put("ok", true);
            result.put("currentPage", requestedPageNo);
            result.put("pageLabel", String.valueOf(requestedPageNo));
            result.put("detailUrls", detailUrls);
            result.put("titles", titles);
            result.put("source", "snapshot-click");
            return result;
        }
        catch (Exception e)
        {
            System.out.println("[gk-touchgal] snapshot click failed: " + e.getMessage());
            return null;
        }
    }

    private String readTouchgalOpenTabUrls(String session)
    {
        try
        {
            String output = runPlaywrightCommand(session, "list");
            return StringUtils.defaultString(output);
        }
        catch (Exception e)
        {
            return "";
        }
    }

    private List<String[]> extractTouchgalCardRefs(String openOutput)
    {
        List<String[]> cards = new ArrayList<String[]>();
        String snapshotText = readPlaywrightSnapshotText(openOutput);
        if (StringUtils.isBlank(snapshotText))
        {
            return cards;
        }
        Pattern buttonPattern = Pattern.compile("^\\s*- button \"(.+?)\" \\[ref=(e\\d+)\\] \\[cursor=pointer\\]:\\s*$",
            Pattern.MULTILINE);
        Matcher matcher = buttonPattern.matcher(snapshotText);
        while (matcher.find())
        {
            String title = StringUtils.trimToEmpty(matcher.group(1));
            String ref = matcher.group(2);
            int refNo = parseRefNo(ref);
            if (refNo < 70)
            {
                continue;
            }
            if (title.length() < 18 || PAGE_LABEL_PATTERN.matcher(title).matches())
            {
                continue;
            }
            cards.add(new String[] { ref, title });
            if (cards.size() >= 24)
            {
                break;
            }
        }
        return cards;
    }

    private String extractTouchgalNextPageRef(String snapshotText)
    {
        if (StringUtils.isBlank(snapshotText))
        {
            return null;
        }
        String[] lines = snapshotText.split("\\r?\\n");
        boolean afterPageLabel = false;
        Pattern iconButtonPattern = Pattern.compile("^\\s*- button \\[ref=(e\\d+)\\] \\[cursor=pointer\\]:\\s*$");
        for (String line : lines)
        {
            if (afterPageLabel)
            {
                Matcher matcher = iconButtonPattern.matcher(line);
                if (matcher.find())
                {
                    return matcher.group(1);
                }
            }
            if (PAGE_LABEL_PATTERN.matcher(line).find())
            {
                afterPageLabel = true;
            }
        }
        return null;
    }

    private JSONObject captureStaticListPage(String siteCode, String listPageUrl)
    {
        String session = "gk-static-list-" + StringUtils.defaultString(siteCode, "site").toLowerCase();
        try
        {
            runPlaywrightCommand(session, "open", listPageUrl);
            Thread.sleep(1800L);
            String output = runPlaywrightCommand(session, "eval", buildStaticListScript(siteCode));
            String json = normalizeCliJson(output);
            if (StringUtils.isBlank(json))
            {
                return null;
            }
            return JSON.parseObject(json);
        }
        catch (Exception e)
        {
            System.out.println("[gk-static-list] browser fallback failed: " + e.getMessage());
            return null;
        }
        finally
        {
            try
            {
                runPlaywrightCommand(session, "close");
            }
            catch (Exception ignore)
            {
            }
        }
    }

    private String buildStaticListScript(String siteCode)
    {
        String escapedSite = StringUtils.defaultString(siteCode).replace("\\", "\\\\").replace("'", "\\'");
        return "async () => {"
            + "const site='" + escapedSite + "';"
            + "const encode=(value)=>'TGJSON:' + btoa(unescape(encodeURIComponent(JSON.stringify(value)))) + ':TGEND';"
            + "const sleep=(ms)=>new Promise(resolve=>setTimeout(resolve, ms));"
            + "await sleep(900);"
            + "const seen=new Set();"
            + "const detailUrls=[];"
            + "const titles=[];"
            + "const clean=(value)=>String(value||'').replace(/\\s+/g,' ').trim();"
            + "const likely=(url)=>{"
            + "  const path=url.pathname.toLowerCase();"
            + "  if (site === 'steambk') return path.includes('/game/') || /^\\/\\d+\\.html$/.test(path) || /^\\/[a-z0-9-]+\\.html$/.test(path);"
            + "  if (site === 'vigame' || site === 'ycyshe') return path.includes('/archives/') || /^\\/\\d+\\.html$/.test(path);"
            + "  return path.length > 1 && path !== '/';"
            + "};"
            + "for (const anchor of Array.from(document.querySelectorAll('a[href]'))) {"
            + "  let url=null;"
            + "  try { url=new URL(anchor.getAttribute('href'), location.href); } catch (error) { continue; }"
            + "  if (!likely(url) || seen.has(url.href)) continue;"
            + "  seen.add(url.href);"
            + "  const card=anchor.closest('article,.posts-item,.post,.item,.card,.entry,.game-item,.list-item') || anchor;"
            + "  const heading=card.querySelector('h1,h2,h3,h4,.title,.entry-title,.post-title');"
            + "  const img=anchor.querySelector('img') || card.querySelector('img');"
            + "  const title=clean((heading && heading.textContent) || anchor.getAttribute('title') || anchor.getAttribute('aria-label') || (img && (img.alt || img.title)) || anchor.textContent);"
            + "  detailUrls.push(url.href);"
            + "  titles.push(/^\\d+$/.test(title) ? '' : title);"
            + "}"
            + "const pageLabel=clean((document.querySelector('.pagination .current, .page-numbers.current, .nav-links .current')||{}).textContent || '');"
            + "return encode({ pageLabel, detailUrls, titles });"
            + "}";
    }

    private String readPlaywrightSnapshotText(String openOutput)
    {
        Matcher matcher = Pattern.compile("\\[Snapshot\\]\\(([^)]+\\.yml)\\)").matcher(StringUtils.defaultString(openOutput));
        if (!matcher.find())
        {
            return null;
        }
        try
        {
            java.nio.file.Path path = java.nio.file.Paths.get(System.getProperty("user.dir"), matcher.group(1));
            return new String(java.nio.file.Files.readAllBytes(path), StandardCharsets.UTF_8);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private int parseRefNo(String ref)
    {
        try
        {
            return Integer.parseInt(StringUtils.defaultString(ref).replaceAll("\\D+", ""));
        }
        catch (Exception e)
        {
            return -1;
        }
    }

    private String buildTouchgalListScript(int requestedPageNo)
    {
        if (requestedPageNo >= 0)
        {
            return "async () => {"
                + "const target=" + requestedPageNo + ";"
                + "const encode=(value)=>'TGJSON:' + btoa(unescape(encodeURIComponent(JSON.stringify(value)))) + ':TGEND';"
                + "const sleep=(ms)=>new Promise(resolve=>setTimeout(resolve, ms));"
                + "await sleep(1200);"
                + "const detail=/^\\/(?=[0-9a-z]{0,7}\\d)[0-9a-z]{8}\\/?$/i;"
                + "const seen=new Set();"
                + "const detailUrls=[];"
                + "const titles=[];"
                + "for (const anchor of Array.from(document.querySelectorAll('a[href]'))) {"
                + "  let url=null;"
                + "  try { url=new URL(anchor.href, location.origin); } catch (error) { continue; }"
                + "  if (!detail.test(url.pathname) || seen.has(url.href)) continue;"
                + "  seen.add(url.href);"
                + "  detailUrls.push(url.href);"
                + "  const heading=anchor.querySelector('h1,h2,h3,h4');"
                + "  const text=((heading ? heading.textContent : anchor.textContent) || '').replace(/\\s+/g,' ').trim();"
                + "  titles.push(text);"
                + "}"
                + "return encode({pageLabel:String(target),currentPage:target,detailUrls,titles});"
                + "}";
        }
        return "async () => {"
            + "const target=" + requestedPageNo + ";"
            + "const encode=(value)=>'TGJSON:' + btoa(unescape(encodeURIComponent(JSON.stringify(value)))) + ':TGEND';"
            + "const sleep=(ms)=>new Promise(resolve=>setTimeout(resolve, ms));"
            + "const visible=(el)=>!!(el && (el.offsetParent || el.getClientRects().length));"
            + "const currentFromUrl=()=>{ try { const raw=new URL(location.href).searchParams.get('page'); const page=Number(raw||'1'); return Number.isFinite(page) && page > 0 ? page : 1; } catch (error) { return 1; } };"
            + "const isPageLabel=(text)=>{ const normalized=(text||'').trim(); const parts=normalized.split('/').map((part)=>part.trim()); return parts.length===2 && parts[0] !== '' && parts[1] !== '' && !Number.isNaN(Number(parts[0])) && !Number.isNaN(Number(parts[1])); };"
            + "const pageLabelButton=()=>Array.from(document.querySelectorAll('button')).find((btn)=>isPageLabel(btn.textContent || ''));"
            + "const getLabel=()=>{ const btn=pageLabelButton(); return btn ? (btn.textContent||'').trim() : ''; };"
            + "const getCurrent=()=>{ const parts=getLabel().split('/').map((part)=>part.trim()); return parts.length===2 && !Number.isNaN(Number(parts[0])) ? Number(parts[0]) : currentFromUrl(); };"
            + "const dispatchInput=(el)=>{ ['focus','input','change','blur'].forEach((name)=>{ const event=new Event(name,{bubbles:true}); el.dispatchEvent(event); }); };"
            + "const setInputValue=(input,value)=>{ const descriptor=Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype,'value'); if (descriptor && descriptor.set) { descriptor.set.call(input,String(value)); } else { input.value=String(value); } dispatchInput(input); };"
            + "const clickPageLabel=async()=>{ const btn=pageLabelButton(); if (!btn) return null; btn.click(); await sleep(250); return btn; };"
            + "const findJumpInput=()=>{"
            + "  const candidates=Array.from(document.querySelectorAll('input')).filter((input)=>visible(input) && !input.disabled && (input.type === 'number' || input.type === 'text'));"
            + "  const dialogCandidates=candidates.filter((input)=>{ const root=input.closest('[role=dialog], [data-overlay-container=true], [data-slot=base]'); return !!root; });"
            + "  const preferred=(dialogCandidates.length ? dialogCandidates : candidates).find((input)=>{"
            + "    const placeholder=(input.placeholder||'').toLowerCase();"
            + "    const aria=(input.getAttribute('aria-label')||'').toLowerCase();"
            + "    const name=(input.name||'').toLowerCase();"
            + "    return /page|页|jump|goto/.test(placeholder) || /page|页|jump|goto/.test(aria) || /page|页|jump|goto/.test(name);"
            + "  });"
            + "  if (preferred) return preferred;"
            + "  return dialogCandidates[0] || candidates[0] || null;"
            + "};"
            + "const findJumpButton=(input)=>{"
            + "  const candidates=Array.from(document.querySelectorAll('button,a')).filter((el)=>visible(el) && !el.disabled);"
            + "  const inputRoot=input ? input.closest('[role=dialog], [data-overlay-container=true], [data-slot=base]') : null;"
            + "  if (inputRoot) {"
            + "    const near=candidates.find((el)=>inputRoot.contains(el) && el !== input && /go|jump|ok|submit|confirm|确定|跳转/.test((el.textContent||'').trim().toLowerCase()));"
            + "    if (near) return near;"
            + "  }"
            + "  return candidates.find((el)=>/go|jump|ok|submit|confirm|确定|跳转/.test((el.textContent||'').trim().toLowerCase())) || null;"
            + "};"
            + "const jumpByInput=async()=>{"
            + "  await clickPageLabel();"
            + "  let input=null;"
            + "  for (let wait=0; wait<8 && !input; wait++) {"
            + "    input=findJumpInput();"
            + "    if (!input) await sleep(250);"
            + "  }"
            + "  if (!input) return false;"
            + "  const button=findJumpButton(input);"
            + "  setInputValue(input,target);"
            + "  if (button) { button.click(); } else { input.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',code:'Enter',which:13,keyCode:13,bubbles:true})); input.dispatchEvent(new KeyboardEvent('keyup',{key:'Enter',code:'Enter',which:13,keyCode:13,bubbles:true})); }"
            + "  for (let wait=0; wait<14; wait++) {"
            + "    await sleep(350);"
            + "    if (getCurrent() === target) return true;"
            + "  }"
            + "  return getCurrent() === target;"
            + "};"
            + "const nextButton=()=>{"
            + "  const label=pageLabelButton();"
            + "  if (!label || !label.parentElement) return null;"
            + "  const buttons=Array.from(label.parentElement.querySelectorAll('button')).filter(visible);"
            + "  const index=buttons.indexOf(label);"
            + "  if (index >= 0 && index + 1 < buttons.length) return buttons[index + 1];"
            + "  return buttons.length ? buttons[buttons.length - 1] : null;"
            + "};"
            + "if (target > 1 && getCurrent() !== target) {"
            + "  const jumped=await jumpByInput();"
            + "  if (!jumped) {"
            + "    for (let guard=0; guard<Math.max(10, target * 4) && getCurrent() < target; guard++) {"
            + "      const before=getCurrent();"
            + "      const btn=nextButton();"
            + "      if (!btn) break;"
            + "      btn.click();"
            + "      for (let wait=0; wait<10; wait++) {"
            + "        await sleep(300);"
            + "        if (getCurrent() > before) break;"
            + "      }"
            + "    }"
            + "  }"
            + "}"
            + "await sleep(600);"
            + "const anchors=Array.from(document.querySelectorAll('a[href]'));"
            + "const links=anchors.map((a)=>a.href).filter(Boolean);"
            + "const titles=anchors.map((a)=>{ const text=(a.textContent||'').replace(/\\s+/g,' ').trim(); return text.replace(/评分\\s*\\d+(?:\\.\\d+)?.*$/,'').trim(); });"
            + "return encode({ pageLabel:getLabel() || String(currentFromUrl()), currentPage:getCurrent(), detailUrls:links, titles:titles });"
            + "}";
    }

    private String runPlaywrightCommand(String session, String... arguments) throws Exception
    {
        List<String> command = new ArrayList<String>();
        command.add(isWindows() ? "npx.cmd" : "npx");
        command.add("--yes");
        command.add("--package");
        command.add("@playwright/cli");
        command.add("playwright-cli");
        if (StringUtils.isNotBlank(session))
        {
            command.add("-s=" + session);
        }
        for (String argument : arguments)
        {
            command.add(argument);
        }

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.directory(new java.io.File(System.getProperty("user.dir")));
        Process process = processBuilder.start();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try
        {
            Future<String> stdoutFuture = executor.submit(() -> readStream(process.getInputStream()));
            Future<String> stderrFuture = executor.submit(() -> readStream(process.getErrorStream()));
            boolean finished = process.waitFor(45, TimeUnit.SECONDS);
            if (!finished)
            {
                process.destroyForcibly();
                throw new ServiceException("浏览器批量采集超时");
            }

            String stdout = stdoutFuture.get(3, TimeUnit.SECONDS);
            String stderr = stderrFuture.get(3, TimeUnit.SECONDS);
            if (process.exitValue() != 0)
            {
                System.out.println("[gk-touchgal] playwright command failed args="
                    + (arguments == null || arguments.length == 0 ? "" : arguments[0])
                    + " stderr=" + previewText(stderr)
                    + " stdout=" + previewText(stdout));
                throw new ServiceException(StringUtils.defaultIfBlank(stderr, "浏览器批量采集执行失败"));
            }
            return StringUtils.defaultString(stdout);
        }
        finally
        {
            executor.shutdownNow();
        }
    }

    private String fetchHtmlWithCurl(String targetUrl, int maxSeconds)
    {
        try
        {
            List<String> command = new ArrayList<String>();
            command.add(isWindows() ? "curl.exe" : "curl");
            command.add("-L");
            command.add("--compressed");
            command.add("--connect-timeout");
            command.add("6");
            command.add("--max-time");
            command.add(String.valueOf(Math.max(6, maxSeconds)));
            command.add("-A");
            command.add("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36");
            command.add(targetUrl);

            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.directory(new java.io.File(System.getProperty("user.dir")));
            Process process = processBuilder.start();
            String stdout = readStream(process.getInputStream());
            String stderr = readStream(process.getErrorStream());
            boolean finished = process.waitFor(Math.max(10, maxSeconds + 4), TimeUnit.SECONDS);
            if (!finished)
            {
                process.destroyForcibly();
                return null;
            }
            if (process.exitValue() != 0)
            {
                return StringUtils.defaultIfBlank(stdout, stderr);
            }
            return stdout;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private String readStream(InputStream inputStream) throws Exception
    {
        try (InputStream source = inputStream; ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
        {
            byte[] buffer = new byte[4096];
            int length;
            while ((length = source.read(buffer)) != -1)
            {
                outputStream.write(buffer, 0, length);
            }
            return new String(outputStream.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private String normalizeCliJson(String raw)
    {
        String normalized = StringUtils.trimToEmpty(raw);
        Matcher encodedResultMatcher = Pattern.compile("\"TGJSON:([A-Za-z0-9+/=]+):TGEND\"").matcher(normalized);
        if (encodedResultMatcher.find())
        {
            try
            {
                return new String(Base64.getDecoder().decode(encodedResultMatcher.group(1)), StandardCharsets.UTF_8);
            }
            catch (Exception ignore)
            {
            }
        }
        int encodedIndex = normalized.indexOf("TGJSON:");
        if (encodedIndex >= 0)
        {
            int encodedStart = encodedIndex + "TGJSON:".length();
            int encodedEnd = normalized.indexOf(":TGEND", encodedStart);
            String encoded = encodedEnd > encodedStart
                ? normalized.substring(encodedStart, encodedEnd)
                : normalized.substring(encodedStart).replaceAll("[^A-Za-z0-9+/=]", "");
            encoded = encoded.replaceAll("[^A-Za-z0-9+/=]", "");
            try
            {
                return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
            }
            catch (Exception ignore)
            {
            }
        }
        if (normalized.startsWith("```"))
        {
            normalized = normalized.replaceAll("(?s)^```(?:json)?\\s*", "");
            normalized = normalized.replaceAll("(?s)\\s*```$", "");
        }
        int start = normalized.indexOf('{');
        int end = normalized.lastIndexOf('}');
        if (start >= 0 && end > start)
        {
            normalized = normalized.substring(start, end + 1);
        }
        if (normalized.startsWith("\"") && normalized.endsWith("\"") && normalized.length() > 1)
        {
            normalized = normalized.substring(1, normalized.length() - 1);
        }
        if (normalized.contains("\\\""))
        {
            normalized = normalized.replace("\\\"", "\"");
        }
        if (normalized.startsWith("\\{"))
        {
            normalized = normalized.substring(1);
        }
        if (normalized.endsWith("\\}") && normalized.length() > 1)
        {
            normalized = normalized.substring(0, normalized.length() - 2) + "}";
        }
        return normalized;
    }

    private String previewText(String text)
    {
        String value = StringUtils.defaultString(text).replaceAll("[\\r\\n\\t]+", " ");
        if (value.length() > 260)
        {
            return value.substring(0, 260);
        }
        return value;
    }

    private String normalizeUrl(String baseUrl, String rawUrl)
    {
        if (StringUtils.isBlank(rawUrl))
        {
            return null;
        }
        String trimmed = rawUrl.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://"))
        {
            return trimmed;
        }
        if (trimmed.startsWith("//"))
        {
            try
            {
                return new URL(baseUrl).getProtocol() + ":" + trimmed;
            }
            catch (Exception e)
            {
                return "https:" + trimmed;
            }
        }
        try
        {
            return new URL(new URL(baseUrl), trimmed).toString();
        }
        catch (Exception e)
        {
            return trimmed;
        }
    }

    private String stripHtml(String html)
    {
        return StringUtils.trimToEmpty(StringUtils.defaultString(html).replaceAll("(?is)<[^>]+>", " ").replaceAll("\\s+", " "));
    }

    private String extractPageLabel(String html)
    {
        Matcher matcher = PAGE_LABEL_PATTERN.matcher(StringUtils.defaultString(html));
        if (matcher.find())
        {
            return matcher.group(1) + "/" + matcher.group(2);
        }
        return null;
    }

    private boolean isWindows()
    {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private String firstNonBlank(String... values)
    {
        if (values == null)
        {
            return null;
        }
        for (String value : values)
        {
            if (StringUtils.isNotBlank(value))
            {
                return value;
            }
        }
        return null;
    }

    private int defaultInt(Integer value)
    {
        return value == null ? 0 : value.intValue();
    }

    private String trimError(String message)
    {
        String value = StringUtils.defaultIfBlank(message, "未知错误");
        return value.length() > 500 ? value.substring(0, 500) : value;
    }
}
