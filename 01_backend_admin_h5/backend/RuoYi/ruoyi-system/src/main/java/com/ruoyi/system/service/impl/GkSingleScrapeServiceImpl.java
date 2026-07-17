package com.ruoyi.system.service.impl;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.GkScrapePayload;
import com.ruoyi.system.domain.GkSourceSite;
import com.ruoyi.system.service.IGkSingleScrapeService;
import com.ruoyi.system.service.IGkSourceSiteService;

@Service
public class GkSingleScrapeServiceImpl implements IGkSingleScrapeService
{
    private static final String TOUCHGAL_BASE_URL = "https://www.touchgal.ink";
    private static final String LABEL_GAME_DESCRIPTION = "\u6e38\u620f\u4ecb\u7ecd";
    private static final String LABEL_GAME_SUMMARY = "\u6e38\u620f\u7b80\u4ecb";
    private static final String LABEL_CONTENT_DESCRIPTION = "\u5185\u5bb9\u4ecb\u7ecd";
    private static final String LABEL_NAME = "\u540d\u79f0";
    private static final String LABEL_TYPE = "\u7c7b\u578b";
    private static final String LABEL_DEVELOPER = "\u5f00\u53d1\u5546";
    private static final String LABEL_PUBLISHER = "\u53d1\u884c\u5546";
    private static final String LABEL_RELEASE_DATE = "\u53d1\u884c\u65e5\u671f";
    private static final String LABEL_PLATFORM = "\u5e73\u53f0";
    private static final String LABEL_LANGUAGE = "\u8bed\u8a00";
    private static final String LABEL_SYSTEM_REQUIREMENTS = "\u7cfb\u7edf\u9700\u6c42";
    private static final String LABEL_CONFIG_REQUIREMENTS = "\u914d\u7f6e\u8981\u6c42";
    private static final String LABEL_SCREENSHOTS = "\u6e38\u620f\u622a\u56fe";
    private static final String LABEL_VERSION_NOTE = "\u7248\u672c\u4ecb\u7ecd";
    private static final String LABEL_GAME_VIDEO = "\u6e38\u620f\u89c6\u9891";
    private static final String LABEL_ABOUT_GAME = "\u5173\u4e8e\u6e38\u620f";
    private static final String LABEL_GUESS_LIKE = "\u731c\u4f60\u559c\u6b22";
    private static final String TOUCHGAL_MENU_TEXT = "open navigation menu";
    private static final int YCYSHE_CONNECT_TIMEOUT_MS = 4000;
    private static final int YCYSHE_READ_TIMEOUT_MS = 5000;
    private static final int YCYSHE_CURL_MAX_SECONDS = 8;

    private static final Pattern META_PATTERN = Pattern.compile(
        "(?is)<meta[^>]+(?:property|name)=[\"']%s[\"'][^>]+content=[\"']([^\"']+)[\"'][^>]*>");
    private static final Pattern TITLE_PATTERN = Pattern.compile("(?is)<title[^>]*>(.*?)</title>");
    private static final Pattern H1_PATTERN = Pattern.compile("(?is)<h1[^>]*>(.*?)</h1>");
    private static final Pattern ARTICLE_TITLE_PATTERN = Pattern.compile("(?is)<h1\\b[^>]*class=[\"'][^\"']*article-title[^\"']*[\"'][^>]*>(.*?)</h1>");
    private static final Pattern IMG_PATTERN = Pattern.compile("(?is)<img[^>]+(?:data-src|src)=[\"']([^\"'#]+)[\"'][^>]*>");
    private static final Pattern LINK_PATTERN = Pattern.compile("(?is)<a[^>]+href=[\"']([^\"'#]+)[\"'][^>]*>(.*?)</a>");
    private static final Pattern SIZE_PATTERN = Pattern.compile("(?i)(\\d+(?:\\.\\d+)?\\s*(?:TB|GB|MB|KB|GiB|MiB|G|M|T))");
    private static final Pattern YEAR_PATTERN = Pattern.compile("\\b(20\\d{2}|19\\d{2})\\b");
    private static final Pattern VERSION_PATTERN = Pattern.compile("(?i)\\b(?:v(?:er(?:sion)?)?\\s*)?\\d+\\.\\d+(?:\\.\\d+){1,3}(?:\\s*(?:build|beta|fix)\\s*\\d+)?\\b");
    private static final Pattern DECIMAL_PATTERN = Pattern.compile("\\b(\\d(?:\\.\\d)?)\\b");
    private static final Pattern URL_PATTERN = Pattern.compile("(https?://[^\\s\"'<>]+)");
    private static final Pattern EXTRACT_PATTERN = Pattern.compile(
        "(?i)(?:提取码|访问码|解压密码|资源解压密码|password|code)\\s*[:：]?\\s*([A-Za-z0-9]{3,8})");
    private static final Pattern TOUCHGAL_ID_PATH = Pattern.compile("/(?=[0-9a-z]{0,7}\\d)[0-9a-z]{8}/?$");
    private static final Pattern TOUCHGAL_INTRO_PATTERN = Pattern.compile(
        "\\\"patch\\\":\\{.*?\\\"introduction\\\":\\\"(.*?)\\\",\\\"banner\\\":",
        Pattern.DOTALL);
    private static final Pattern TOUCHGAL_PATCH_ID_ESCAPED_PATTERN = Pattern.compile("\\\\\"patch\\\\\":\\{\\\\\"id\\\\\":(\\d+),");
    private static final Pattern TOUCHGAL_PATCH_ID_RAW_PATTERN = Pattern.compile("\"patch\":\\{\"id\":(\\d+),");
    private static final Pattern TOUCHGAL_MARKDOWN_IMAGE_PATTERN = Pattern.compile("!\\[[^\\]]*\\]\\((https?://[^)]+)\\)");
    private static final Pattern TOUCHGAL_OFFICIAL_SIZE_PATTERN = Pattern.compile(
        "TouchGal\\s*.*?(\\d+(?:\\.\\d+)?\\s*(?:TB|GB|MB|KB))");
    private static final Pattern TOUCHGAL_PRIMARY_LINK_PATTERN = Pattern.compile("https://pan\\.touchgal\\.net/s/[A-Za-z0-9]+");
    private static final Pattern STEAMBK_INTERNAL_DOWNLOAD_PATTERN = Pattern.compile(
        "(?i)(/wp-content/plugins/erphpdown/download\\.php\\?postid=\\d+)");
    private static final Pattern VIGAME_QUARK_IMAGE_PATTERN = Pattern.compile("httpspanquarkcns([A-Za-z0-9]+)kuake", Pattern.CASE_INSENSITIVE);
    private static final String PARSER_NAME = "single-detail-scrape-v3";
    private static final String COOKIE_DIR_NAME = "storage/scraper-cookies";
    private static final int STEAMBK_CONNECT_TIMEOUT_MS = 5000;
    private static final int STEAMBK_READ_TIMEOUT_MS = 5000;
    private static final int STEAMBK_CURL_MAX_SECONDS = 6;

    @Autowired
    private IGkSourceSiteService sourceSiteService;

    @Override
    public GkScrapePayload scrapeDetail(Long sourceSiteId, String detailUrl)
    {
        GkSourceSite sourceSite = sourceSiteService.selectSourceSiteById(sourceSiteId);
        if (sourceSite == null || !"0".equals(sourceSite.getStatus()))
        {
            throw new ServiceException("采集站点不存在或已停用");
        }
        if (StringUtils.isBlank(detailUrl))
        {
            throw new ServiceException("请输入站点详情链接");
        }

        validateSiteUrl(sourceSite, detailUrl);

        if ("touchgal".equalsIgnoreCase(sourceSite.getSiteCode()))
        {
            GkScrapePayload apiPayload = scrapeTouchgalApiDetail(sourceSite, detailUrl);
            if (apiPayload != null && StringUtils.isNotBlank(apiPayload.getGameName()))
            {
                String html = "";
                if (StringUtils.isBlank(apiPayload.getPrimaryDownloadUrl()))
                {
                    try
                    {
                        html = fetchDetailHtml(sourceSite.getSiteCode(), detailUrl);
                        applyTouchgalMetadataStable(detailUrl, apiPayload, html);
                    }
                    catch (Exception ignored)
                    {
                        html = "";
                    }
                }
                if (StringUtils.isBlank(apiPayload.getPrimaryDownloadUrl()))
                {
                    enrichTouchgalBrowserResource(detailUrl, apiPayload);
                }
                return postProcessTouchgalPayload(apiPayload, html);
            }
        }

        String html = fetchDetailHtml(sourceSite.getSiteCode(), detailUrl);

        GkScrapePayload payload = parseDetail(sourceSite, detailUrl, html);
        if (shouldUseRenderedFallback(sourceSite.getSiteCode(), payload))
        {
            RenderedSnapshot snapshot = renderDynamicDetail(sourceSite.getSiteCode(), detailUrl);
            if (snapshot != null && StringUtils.isNotBlank(snapshot.getHtml()))
            {
                GkScrapePayload renderedPayload = parseDetail(sourceSite, detailUrl, snapshot.getHtml());
                payload = mergePayload(sourceSite.getSiteCode(), payload, renderedPayload);
            }
        }

        if (StringUtils.isBlank(payload.getGameName()))
        {
            throw new ServiceException("详情页已抓取，但未能解析出游戏名称，请确认当前链接是单个游戏详情页");
        }
        if ("touchgal".equalsIgnoreCase(sourceSite.getSiteCode()))
        {
            return postProcessTouchgalPayload(payload, html);
        }
        return payload;
    }

    private GkScrapePayload postProcessTouchgalPayload(GkScrapePayload payload, String html)
    {
        payload.setScreenshotUrls(filterUsefulImages(payload.getScreenshotUrls()));
        if (StringUtils.isBlank(payload.getDescription()) || StringUtils.containsIgnoreCase(payload.getSummary(), "open navigation menu"))
        {
            String fallbackIntroduction = extractTouchgalBestIntroductionStable(html);
            if (StringUtils.isNotBlank(fallbackIntroduction))
            {
                payload.setDescription(fallbackIntroduction);
                payload.setSummary(cleanSummary(extractFirstParagraph(fallbackIntroduction)));
            }
        }
        if (StringUtils.isNotBlank(payload.getDescription()))
        {
            String introduction = normalizeGameIntroductionStable(payload.getDescription());
            payload.setDescription(introduction);
            payload.setSummary(cleanSummary(extractFirstParagraph(introduction)));
        }
        payload.setPrimaryExtractCode(sanitizeExtractCode(payload.getPrimaryExtractCode()));
        payload.setInitialVersionName(null);
        payload.setInitialVersionCode(null);
        if (looksLikeNoiseSize(payload.getInitialFileSizeText()))
        {
            payload.setInitialFileSizeText(null);
        }
        return payload;
    }

    private GkScrapePayload scrapeTouchgalApiDetail(GkSourceSite sourceSite, String detailUrl)
    {
        String uniqueId = extractTouchgalUniqueId(detailUrl);
        if (StringUtils.isBlank(uniqueId))
        {
            return null;
        }

        JSONObject result = fetchTouchgalApiDetail(uniqueId, detailUrl);
        JSONObject patch = result == null ? null : result.getJSONObject("patch");
        if (patch == null || patch.getLong("id") == null)
        {
            return null;
        }

        GkScrapePayload payload = new GkScrapePayload();
        payload.setSourceSiteCode(sourceSite.getSiteCode());
        payload.setSourceSiteName(sourceSite.getSiteName());
        payload.setMatchedUrl(detailUrl);
        payload.setParserName(PARSER_NAME);
        payload.setParserNote("TouchGal API");
        payload.setGameName(cleanTitleSafe(patch.getString("name")));

        JSONArray aliases = patch.getJSONArray("alias");
        if (aliases != null && !aliases.isEmpty())
        {
            payload.setSubName(StringUtils.trimToNull(aliases.getString(0)));
        }

        String rawIntroduction = patch.getString("introduction");
        payload.setScreenshotUrls(extractMarkdownImageUrls(rawIntroduction));
        String introduction = normalizeGameIntroductionStable(rawIntroduction);
        if (StringUtils.isNotBlank(introduction))
        {
            payload.setDescription(cleanDescription(introduction));
            payload.setSummary(cleanSummary(extractFirstParagraph(introduction)));
        }

        String banner = StringUtils.trimToNull(patch.getString("banner"));
        payload.setCoverUrl(banner);
        payload.setIconUrl(banner);
        payload.setTagText(firstNonBlank(joinJsonArray(patch.getJSONArray("tags"), 8), "Galgame"));
        payload.setGameTypeText(joinJsonArray(patch.getJSONArray("type"), 8));
        payload.setPlatformText(joinJsonArray(patch.getJSONArray("platform"), 8));
        payload.setLanguageText(joinJsonArray(patch.getJSONArray("language"), 8));
        payload.setPublishYear(extractPublishYear(StringUtils.defaultString(payload.getTagText()) + " " + StringUtils.defaultString(introduction)));

        JSONObject ratingSummary = patch.getJSONObject("ratingSummary");
        if (ratingSummary != null && ratingSummary.getBigDecimal("average") != null)
        {
            payload.setScoreValue(ratingSummary.getBigDecimal("average"));
        }

        applyTouchgalSelectedResource(payload, result.getJSONObject("selectedResource"));
        applyTouchgalApiResource(payload, result.getJSONArray("resources"));
        return payload;
    }

    private JSONObject fetchTouchgalApiDetail(String uniqueId, String detailUrl)
    {
        String script = buildTouchgalApiDetailScript(uniqueId);
        String session = "gk-touchgal-api-" + uniqueId + "-" + System.currentTimeMillis();
        try
        {
            runPlaywrightCommand(session, "open", StringUtils.defaultIfBlank(detailUrl, TOUCHGAL_BASE_URL + "/" + uniqueId));
            Thread.sleep(1200L);
            JSONObject result = parseTouchgalApiDetailResult(runPlaywrightCommand(session, "eval", script, "--raw"));
            if (result != null)
            {
                return result;
            }
            runPlaywrightCommand(session, "open", TOUCHGAL_BASE_URL + "/galgame");
            Thread.sleep(1200L);
            return parseTouchgalApiDetailResult(runPlaywrightCommand(session, "eval", script, "--raw"));
        }
        catch (ServiceException first)
        {
            try
            {
                runPlaywrightCommand(session, "open", TOUCHGAL_BASE_URL + "/galgame");
                Thread.sleep(1200L);
                return parseTouchgalApiDetailResult(runPlaywrightCommand(session, "eval", script, "--raw"));
            }
            catch (Exception ignore)
            {
                return null;
            }
        }
        catch (Exception e)
        {
            throw new ServiceException("浏览器渲染采集失败: "
                + StringUtils.left(StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName()), 180));
        }
        finally
        {
            try
            {
                runPlaywrightCommand(session, "close");
            }
            catch (Exception ignored)
            {
            }
        }
    }

    private JSONObject parseTouchgalApiDetailResult(String output)
    {
        try
        {
            String json = normalizeCliJson(output);
            if (StringUtils.isBlank(json))
            {
                return null;
            }
            JSONObject result = JSON.parseObject(json);
            if (result == null || !result.getBooleanValue("ok"))
            {
                System.out.println("[gk-touchgal-api] unparseable result=" + StringUtils.left(StringUtils.defaultString(json), 300));
                return null;
            }
            return result;
        }
        catch (Exception e)
        {
            System.out.println("[gk-touchgal-api] parse failed output=" + StringUtils.left(StringUtils.defaultString(output), 300)
                + " error=" + StringUtils.left(StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName()), 180));
            return null;
        }
    }

    private String buildTouchgalApiDetailScript(String uniqueId)
    {
        String uid = JSON.toJSONString(uniqueId);
        String script = "(async()=>{"
            + "const uid=" + uid + ";"
            + "try {"
            + "const patchResp=await fetch('" + TOUCHGAL_BASE_URL + "/api/patch?uniqueId='+encodeURIComponent(uid),{credentials:'include',headers:{accept:'application/json, text/plain, */*'}});"
            + "const patch=await patchResp.json();"
            + "if(!patch||!patch.id){return JSON.stringify({ok:false,status:patchResp.status,patch});}"
            + "let resources=[];"
            + "try{const resResp=await fetch('" + TOUCHGAL_BASE_URL + "/api/patch/resource?patchId='+encodeURIComponent(patch.id),{credentials:'include',headers:{accept:'application/json, text/plain, */*'}});resources=await resResp.json();}catch(error){resources=[];}"
            + "const slimPatch={id:patch.id,uniqueId:patch.uniqueId,name:patch.name,introduction:patch.introduction,banner:patch.banner,type:patch.type,language:patch.language,platform:patch.platform,tags:patch.tags,alias:patch.alias,ratingSummary:patch.ratingSummary};"
            + "const isDownload=v=>{const s=String(v||'').toLowerCase();return s.includes('pan.touchgal.net')||s.includes('touchgal.net/s/')||s.includes('touchgal.ink/redirect?url=')||s.includes('pan.baidu')||s.includes('pan.quark')||s.includes('quark.cn')||s.includes('123pan')||s.includes('123684')||s.includes('123865')||s.includes('lanzou')||s.includes('aliyundrive')||s.includes('alipan')||s.includes('uc.cn')||s.includes('pan.xunlei');};"
            + "const pickResource=officialOnly=>{for(const r of (Array.isArray(resources)?resources:[])){if(!r||String(r.section||'').toLowerCase()!=='galgame')continue;const links=Array.isArray(r.links)?r.links:[];for(const l of links){const content=String((l&&(l.content||l.url||l.link||l.downloadUrl||l.download_url||l.href))||'').trim();const storage=String((l&&l.storage)||'').trim();const official=storage.toLowerCase()==='touchgal'||Number(r.userId)===1;if(officialOnly&&!official)continue;if(!isDownload(content))continue;return {section:r.section,userId:r.userId,storage:storage,size:l&&l.size,code:l&&l.code,content:content,official:official};}}return null;};"
            + "const selectedResource=pickResource(true)||pickResource(false);"
            + "const slimResources=selectedResource?[{section:selectedResource.section,userId:selectedResource.userId,links:[{storage:selectedResource.storage,size:selectedResource.size,code:selectedResource.code,content:selectedResource.content}]}]:[];"
            + "return JSON.stringify({ok:true,patch:slimPatch,selectedResource:selectedResource,resources:slimResources});"
            + "} catch(error) { return JSON.stringify({ok:false,error:String(error)}); }"
            + "})()";
        return wrapPlaywrightEvalScript(script);
    }

    private String wrapPlaywrightEvalScript(String script)
    {
        String encoded = Base64.getEncoder().encodeToString(StringUtils.defaultString(script).getBytes(StandardCharsets.UTF_8));
        return "eval(new TextDecoder().decode(Uint8Array.from(atob('" + encoded + "'),c=>c.charCodeAt(0))))";
    }

    private void applyTouchgalSelectedResource(GkScrapePayload payload, JSONObject selected)
    {
        if (selected == null)
        {
            return;
        }

        String content = StringUtils.trimToNull(selected.getString("content"));
        if (!isDownloadCandidate(content, content))
        {
            return;
        }

        payload.setPrimaryDownloadUrl(content);
        payload.setPrimaryDownloadProvider(firstNonBlank(inferProvider(content), inferProvider(selected.getString("storage")), "TouchGal Resource Disk"));
        payload.setPrimaryExtractCode(sanitizeExtractCode(selected.getString("code")));
        String size = normalizeSize(selected.getString("size"));
        if (StringUtils.isNotBlank(size))
        {
            payload.setInitialFileSizeText(size);
        }
    }

    private void applyTouchgalApiResource(GkScrapePayload payload, JSONArray resources)
    {
        JSONObject selected = selectTouchgalApiResource(resources, true);
        if (selected == null)
        {
            selected = selectTouchgalApiResource(resources, false);
        }
        if (selected == null)
        {
            return;
        }

        JSONObject link = selected.getJSONObject("link");
        String content = link == null ? null : StringUtils.trimToNull(link.getString("content"));
        if (StringUtils.isBlank(content))
        {
            return;
        }

        payload.setPrimaryDownloadUrl(content);
        payload.setPrimaryDownloadProvider(firstNonBlank(inferProvider(content), inferProvider(selected.getString("storage")), "TouchGal Resource Disk"));
        payload.setPrimaryExtractCode(sanitizeExtractCode(link.getString("code")));
        String size = normalizeSize(link.getString("size"));
        if (StringUtils.isNotBlank(size))
        {
            payload.setInitialFileSizeText(size);
        }
    }

    private JSONObject selectTouchgalApiResource(JSONArray resources, boolean officialOnly)
    {
        if (resources == null)
        {
            return null;
        }
        for (int i = 0; i < resources.size(); i++)
        {
            JSONObject resource = resources.getJSONObject(i);
            if (resource == null || !"galgame".equalsIgnoreCase(resource.getString("section")))
            {
                continue;
            }
            JSONArray links = resource.getJSONArray("links");
            if (links == null)
            {
                continue;
            }
            for (int j = 0; j < links.size(); j++)
            {
                JSONObject link = links.getJSONObject(j);
                String content = link == null ? null : link.getString("content");
                boolean official = link != null && "touchgal".equalsIgnoreCase(link.getString("storage"))
                    || Integer.valueOf(1).equals(resource.getInteger("userId"));
                if (officialOnly && !official)
                {
                    continue;
                }
                if (!isDownloadCandidate(content, content))
                {
                    continue;
                }
                JSONObject selected = new JSONObject();
                selected.put("storage", link.getString("storage"));
                selected.put("userId", resource.getInteger("userId"));
                selected.put("link", link);
                return selected;
            }
        }
        return null;
    }

    private String extractTouchgalUniqueId(String detailUrl)
    {
        try
        {
            String path = new URL(detailUrl).getPath();
            Matcher matcher = TOUCHGAL_ID_PATH.matcher(path);
            if (matcher.matches())
            {
                return path.replaceAll("^/|/$", "");
            }
        }
        catch (Exception ignore)
        {
            return null;
        }
        return null;
    }

    private List<String> extractMarkdownImageUrls(String markdown)
    {
        Set<String> urls = new LinkedHashSet<String>();
        Matcher matcher = TOUCHGAL_MARKDOWN_IMAGE_PATTERN.matcher(StringUtils.defaultString(markdown));
        while (matcher.find())
        {
            String url = StringUtils.trimToNull(matcher.group(1));
            if (StringUtils.isNotBlank(url) && isUsefulImage(url) && !StringUtils.containsIgnoreCase(url, "favicon"))
            {
                urls.add(url);
            }
        }
        return new ArrayList<String>(urls);
    }

    private String joinJsonArray(JSONArray array, int maxItems)
    {
        if (array == null || array.isEmpty())
        {
            return null;
        }
        List<String> values = new ArrayList<String>();
        for (int i = 0; i < array.size() && values.size() < maxItems; i++)
        {
            String value = StringUtils.trimToNull(array.getString(i));
            if (StringUtils.isNotBlank(value))
            {
                values.add(value);
            }
        }
        return values.isEmpty() ? null : StringUtils.join(values, " / ");
    }

    private void validateSiteUrl(GkSourceSite sourceSite, String detailUrl)
    {
        if (StringUtils.isBlank(sourceSite.getBaseUrl()))
        {
            return;
        }
        try
        {
            URL source = new URL(sourceSite.getBaseUrl());
            URL detail = new URL(detailUrl);
            if (!StringUtils.equalsIgnoreCase(source.getHost(), detail.getHost()))
            {
                throw new ServiceException("详情链接与所选采集站点不匹配");
            }
            if (!isLikelyDetailPath(sourceSite.getSiteCode(), detail.getPath()))
            {
                throw new ServiceException("当前链接看起来不是单个游戏详情页，请粘贴站点内具体游戏的详情链接");
            }
        }
        catch (MalformedURLException e)
        {
            throw new ServiceException("详情链接格式不正确");
        }
    }

    private boolean isLikelyDetailPath(String siteCode, String path)
    {
        if (StringUtils.isBlank(path))
        {
            return false;
        }
        String value = path.toLowerCase();
        if ("touchgal".equalsIgnoreCase(siteCode))
        {
            return TOUCHGAL_ID_PATH.matcher(value).matches();
        }
        if ("steambk".equalsIgnoreCase(siteCode))
        {
            return value.contains("/game/") || value.matches("/\\d+\\.html");
        }
        if ("vigame".equalsIgnoreCase(siteCode) || "ycyshe".equalsIgnoreCase(siteCode))
        {
            return value.contains("/archives/") || value.matches("/\\d+\\.html");
        }
        return value.length() > 1 && !"/".equals(value);
    }

    private String fetchHtml(String detailUrl)
    {
        return fetchHtml(detailUrl, null);
    }

    private String fetchHtml(String detailUrl, String referer)
    {
        return fetchHtml(detailUrl, referer, 15000, 15000);
    }

    private String fetchDetailHtml(String siteCode, String detailUrl)
    {
        String lastError = null;
        String html = fetchHtml(detailUrl);
        if (isUsableDetailHtml(siteCode, html))
        {
            return html;
        }
        lastError = describeUnusableDetailHtml(siteCode, html, "http");

        String curlHtml = fetchHtmlWithCurl(detailUrl, detailUrl, null, "steambk".equalsIgnoreCase(siteCode) ? 12 : 8);
        if (isUsableDetailHtml(siteCode, curlHtml))
        {
            return curlHtml;
        }
        lastError = describeUnusableDetailHtml(siteCode, curlHtml, "curl");

        if ("steambk".equalsIgnoreCase(siteCode) || "ycyshe".equalsIgnoreCase(siteCode))
        {
            try
            {
                RenderedSnapshot snapshot = captureRenderedPage(detailUrl, null, "steambk".equalsIgnoreCase(siteCode) ? 14000L : 1400L);
                if (snapshot != null && isUsableDetailHtml(siteCode, snapshot.getHtml()))
                {
                    return snapshot.getHtml();
                }
                lastError = describeUnusableDetailHtml(siteCode, snapshot == null ? null : snapshot.getHtml(), "browser");
            }
            catch (ServiceException ex)
            {
                lastError = ex.getMessage();
            }
        }
        if ("steambk".equalsIgnoreCase(siteCode))
        {
            lastError = "SteamBK detail scrape failed: "
                + StringUtils.left(StringUtils.defaultIfBlank(lastError, "no parseable detail html"), 180);
            throw new ServiceException(StringUtils.defaultIfBlank(lastError, "站点详情页抓取失败，请检查链接是否可访问"));
        }
        return StringUtils.defaultIfBlank(curlHtml, html);
    }

    private String describeUnusableDetailHtml(String siteCode, String html, String channel)
    {
        String content = StringUtils.defaultString(html);
        if (StringUtils.isBlank(content))
        {
            return channel + " empty response";
        }
        String title = StringUtils.defaultString(extractTagContent(content, TITLE_PATTERN));
        String text = StringUtils.left(StringUtils.trimToEmpty(toPlainText(content)).replaceAll("\\s+", " "), 120);
        if ("steambk".equalsIgnoreCase(siteCode) && (content.contains("/_guard/") || content.contains("_guard/")))
        {
            return channel + " blocked by guard, title=" + title;
        }
        return channel + " unusable html length=" + content.length() + ", title=" + title + ", text=" + text;
    }

    private boolean isUsableDetailHtml(String siteCode, String html)
    {
        String content = StringUtils.defaultString(html);
        if (content.length() < 300)
        {
            return false;
        }
        if ("steambk".equalsIgnoreCase(siteCode)
            && (content.contains("/_guard/") || content.contains("_guard/")))
        {
            return false;
        }
        if ("steambk".equalsIgnoreCase(siteCode))
        {
            String text = toPlainText(content);
            return StringUtils.isNotBlank(extractTagContent(content, TITLE_PATTERN))
                && (text.contains("\u6e38\u620f\u5927\u5c0f")
                    || text.contains("\u6e38\u620f\u4ecb\u7ecd")
                    || text.contains("\u7cfb\u7edf\u9700\u6c42")
                    || text.contains("\u7acb\u5373\u4e0b\u8f7d"));
        }
        if ("ycyshe".equalsIgnoreCase(siteCode))
        {
            String title = firstNonBlank(
                extractMeta(content, "og:title"),
                extractTagContent(content, ARTICLE_TITLE_PATTERN),
                extractTagContent(content, H1_PATTERN),
                extractTagContent(content, TITLE_PATTERN));
            String text = toPlainText(content);
            return StringUtils.isNotBlank(title)
                && !StringUtils.containsIgnoreCase(title, "Just a moment")
                && !StringUtils.containsIgnoreCase(text, "Enable JavaScript and cookies to continue");
        }
        return true;
    }

    private String fetchHtml(String detailUrl, String referer, int connectTimeoutMillis, int readTimeoutMillis)
    {
        try
        {
            HttpURLConnection connection = openConnection(detailUrl,
                "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
                referer,
                connectTimeoutMillis,
                readTimeoutMillis);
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

    private GkScrapePayload parseDetail(GkSourceSite sourceSite, String detailUrl, String html)
    {
        String cleanedHtml = StringUtils.defaultString(html).replace("\uFEFF", "");
        String text = toPlainText(cleanedHtml);

        GkScrapePayload payload = new GkScrapePayload();
        payload.setSourceSiteCode(sourceSite.getSiteCode());
        payload.setSourceSiteName(sourceSite.getSiteName());
        payload.setMatchedUrl(detailUrl);
        payload.setParserName(PARSER_NAME);
        payload.setParserNote("?????????????????????????? HTML ??");

        payload.setGameName(cleanTitleSafe(firstNonBlank(
            extractMeta(cleanedHtml, "og:title"),
            extractMeta(cleanedHtml, "twitter:title"),
            extractTagContent(cleanedHtml, ARTICLE_TITLE_PATTERN),
            extractTagContent(cleanedHtml, H1_PATTERN),
            extractTagContent(cleanedHtml, TITLE_PATTERN))));
        if ("ycyshe".equalsIgnoreCase(sourceSite.getSiteCode()))
        {
            payload.setGameName(cleanYcysheGameTitleSafe(firstNonBlank(
                extractTagContent(cleanedHtml, ARTICLE_TITLE_PATTERN),
                extractMeta(cleanedHtml, "og:title"),
                extractMeta(cleanedHtml, "twitter:title"),
                extractTagContent(cleanedHtml, H1_PATTERN),
                extractTagContent(cleanedHtml, TITLE_PATTERN),
                payload.getGameName())));
        }
        if ("steambk".equalsIgnoreCase(sourceSite.getSiteCode()))
        {
            payload.setGameName(cleanSteambkGameTitle(firstNonBlank(
                payload.getGameName(),
                extractSteambkTitleFromText(text),
                extractTagContent(cleanedHtml, TITLE_PATTERN))));
        }
        payload.setSummary(cleanSummary(firstNonBlank(
            extractMeta(cleanedHtml, "description"),
            extractSection(text, "????", "????", "????", "??"),
            firstNonBlankLine(text, 40, 180))));
        payload.setDescription(cleanDescription(firstNonBlank(
            extractSection(text, "????", "????", "????", "????"),
            extractSection(text, "??"),
            text)));

        payload.setCoverUrl(firstNonBlank(
            normalizeUrl(detailUrl, extractMeta(cleanedHtml, "og:image")),
            normalizeUrl(detailUrl, extractMeta(cleanedHtml, "twitter:image")),
            firstImage(detailUrl, cleanedHtml)));
        payload.setIconUrl(payload.getCoverUrl());
        payload.setScreenshotUrls(collectImages(detailUrl, cleanedHtml, payload.getCoverUrl()));

        payload.setTagText(detectTags(text));
        payload.setDeveloperName(extractLabeledValue(text, "???", "????", "???", "??"));
        payload.setPublisherName(extractLabeledValue(text, "???", "??", "???"));
        payload.setPlatformText(firstNonBlank(extractLabeledValue(text, "??"), detectPlatform(text)));
        payload.setLanguageText(firstNonBlank(extractLabeledValue(text, "??"), detectLanguage(text)));
        payload.setPublishYear(extractPublishYear(text));
        payload.setGameTypeText(firstNonBlank(
            extractLabeledValue(text, "????", "??", "??"),
            detectGameType(text)));
        payload.setScoreValue(extractScore(sourceSite.getSiteCode(), text));
        payload.setInitialVersionName(firstNonBlank(
            normalizeVersion(extractLabeledValue(text, "游戏版本", "版本号", "版本", "更新版本")),
            extractVersion(text)));
        payload.setInitialVersionCode(payload.getInitialVersionName());
        payload.setInitialFileSizeText(cleanFileSize(firstNonBlank(
            normalizeSize(extractLabeledValue(text, "游戏大小", "文件大小", "容量", "资源大小")),
            extractSize(text))));

        DownloadInfo downloadInfo = extractDownloadInfo(sourceSite.getSiteCode(), detailUrl, cleanedHtml, text);
        payload.setPrimaryDownloadUrl(downloadInfo.url);
        payload.setPrimaryExtractCode(downloadInfo.extractCode);
        payload.setPrimaryDownloadProvider(downloadInfo.provider);

        applySiteSpecificFixes(sourceSite.getSiteCode(), detailUrl, payload, cleanedHtml, text);
        payload.setSystemRequirementText(firstNonBlank(payload.getSystemRequirementText(), cleanDescription(extractSystemRequirementText(cleanedHtml, text))));
        payload.setTechSpecText(firstNonBlank(payload.getTechSpecText(), buildTechSpecText(payload)));
        finalizePayload(sourceSite.getSiteCode(), cleanedHtml, detailUrl, payload);
        payload.setInitialFileSizeText(cleanFileSize(payload.getInitialFileSizeText()));
        return payload;
    }

    private boolean shouldUseRenderedFallback(String siteCode, GkScrapePayload payload)
    {
        if ("touchgal".equalsIgnoreCase(siteCode))
        {
            return StringUtils.isBlank(payload.getPrimaryDownloadUrl()) || payload.getScreenshotUrls().isEmpty();
        }
        return false;
    }

    private RenderedSnapshot renderDynamicDetail(String siteCode, String detailUrl)
    {
        try
        {
            String session = "gk-scrape-" + System.currentTimeMillis();
            runPlaywrightCommand(session, "open", detailUrl);
            if ("touchgal".equalsIgnoreCase(siteCode))
            {
                runPlaywrightCommand(session, "eval", buildTouchgalOpenResourceScript());
                Thread.sleep(1800L);
            }

            String output = runPlaywrightCommand(
                session,
                "eval",
                "JSON.stringify({url: location.href, html: document.documentElement.outerHTML})",
                "--raw");
            runPlaywrightCommand(session, "close");

            String jsonLine = normalizeCliJson(output);
            if (StringUtils.isBlank(jsonLine))
            {
                return null;
            }

            JSONObject object = JSON.parseObject(jsonLine);
            RenderedSnapshot snapshot = new RenderedSnapshot();
            snapshot.setHtml(object.getString("html"));
            snapshot.setUrl(object.getString("url"));
            return snapshot;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private String readStream(InputStream inputStream) throws Exception
    {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int length;
        while ((length = inputStream.read(buffer)) != -1)
        {
            outputStream.write(buffer, 0, length);
        }
        return new String(outputStream.toByteArray(), StandardCharsets.UTF_8);
    }

    private String readStreamQuietly(InputStream inputStream)
    {
        try
        {
            return readStream(inputStream);
        }
        catch (Exception e)
        {
            return "";
        }
    }

    private boolean useAsyncProcessRead()
    {
        return !"false".equalsIgnoreCase(System.getProperty("gk.scrape.asyncProcessRead"));
    }

    private String findLastJsonLine(String text)
    {
        if (StringUtils.isBlank(text))
        {
            return null;
        }
        String[] lines = text.split("\\r?\\n");
        for (int i = lines.length - 1; i >= 0; i--)
        {
            String line = StringUtils.trimToEmpty(lines[i]);
            if ((line.startsWith("{") && line.endsWith("}"))
                || (line.startsWith("\"{") && line.endsWith("}\""))
                || (line.startsWith("\"") && line.endsWith("\"") && line.contains("\\\"url\\\"")))
            {
                return line;
            }
        }
        return null;
    }

    private String normalizeCliJson(String text)
    {
        if (StringUtils.isBlank(text))
        {
            return null;
        }
        String jsonLine = findLastJsonLine(text);
        if (StringUtils.isBlank(jsonLine))
        {
            String trimmed = StringUtils.trimToEmpty(text);
            int objectEnd = trimmed.lastIndexOf('}');
            int objectStart = objectEnd > 0 ? trimmed.lastIndexOf('{', objectEnd) : -1;
            if (objectStart >= 0 && objectEnd > objectStart)
            {
                jsonLine = trimmed.substring(objectStart, objectEnd + 1);
            }
            else
            {
                jsonLine = trimmed;
            }
        }
        if (jsonLine.startsWith("\"") && jsonLine.endsWith("\""))
        {
            return JSON.parseObject("{\"value\":" + jsonLine + "}").getString("value");
        }
        return jsonLine;
    }

    private String runPlaywrightCommand(String session, String... arguments) throws Exception
    {
        List<String> command = new ArrayList<String>();
        command.add(isWindows() ? "npx.cmd" : "npx");
        command.add("--yes");
        command.add("--package");
        command.add("@playwright/cli");
        command.add("playwright-cli");
        command.add("-s=" + session);
        for (String argument : arguments)
        {
            command.add(argument);
        }

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.directory(new java.io.File(System.getProperty("user.dir")));
        Process process = processBuilder.start();
        if (useAsyncProcessRead())
        {
            CompletableFuture<String> stdoutFuture = CompletableFuture.supplyAsync(() -> readStreamQuietly(process.getInputStream()));
            CompletableFuture<String> stderrFuture = CompletableFuture.supplyAsync(() -> readStreamQuietly(process.getErrorStream()));
            boolean finished = process.waitFor(90, TimeUnit.SECONDS);
            if (!finished)
            {
                process.destroyForcibly();
                throw new ServiceException("浏览器渲染采集超时");
            }
            String stdout = stdoutFuture.get(3, TimeUnit.SECONDS);
            String stderr = stderrFuture.get(3, TimeUnit.SECONDS);
            if (process.exitValue() != 0)
            {
                throw new ServiceException(StringUtils.left(StringUtils.defaultIfBlank(stderr, stdout), 300));
            }
            return StringUtils.defaultIfBlank(stdout, stderr);
        }
        String stdout = readStream(process.getInputStream());
        String stderr = readStream(process.getErrorStream());
        boolean finished = process.waitFor(90, TimeUnit.SECONDS);
        if (!finished)
        {
            process.destroyForcibly();
            throw new ServiceException("浏览器渲染采集超时");
        }
        if (process.exitValue() != 0)
        {
            throw new ServiceException(StringUtils.defaultIfBlank(stderr, stdout));
        }
        return StringUtils.defaultIfBlank(stdout, stderr);
    }

    private GkScrapePayload mergePayload(String siteCode, GkScrapePayload basePayload, GkScrapePayload renderedPayload)
    {
        if (basePayload == null)
        {
            return renderedPayload;
        }
        if (renderedPayload == null)
        {
            return basePayload;
        }

        if ("touchgal".equalsIgnoreCase(siteCode))
        {
            basePayload.setPrimaryDownloadUrl(firstNonBlank(renderedPayload.getPrimaryDownloadUrl(), basePayload.getPrimaryDownloadUrl()));
            basePayload.setPrimaryExtractCode(firstNonBlank(sanitizeExtractCode(renderedPayload.getPrimaryExtractCode()), sanitizeExtractCode(basePayload.getPrimaryExtractCode())));
            basePayload.setPrimaryDownloadProvider(firstNonBlank(renderedPayload.getPrimaryDownloadProvider(), basePayload.getPrimaryDownloadProvider()));
            basePayload.setCoverUrl(firstNonBlank(basePayload.getCoverUrl(), renderedPayload.getCoverUrl()));
            basePayload.setIconUrl(firstNonBlank(basePayload.getIconUrl(), renderedPayload.getIconUrl()));
            if (basePayload.getScreenshotUrls().isEmpty() && !renderedPayload.getScreenshotUrls().isEmpty())
            {
                basePayload.setScreenshotUrls(renderedPayload.getScreenshotUrls());
            }
            basePayload.setParserName(firstNonBlank(renderedPayload.getParserName(), basePayload.getParserName()));
            basePayload.setParserNote(firstNonBlank(renderedPayload.getParserNote(), basePayload.getParserNote()));
            return basePayload;
        }

        basePayload.setGameName(firstNonBlank(renderedPayload.getGameName(), basePayload.getGameName()));
        basePayload.setSubName(firstNonBlank(renderedPayload.getSubName(), basePayload.getSubName()));
        basePayload.setSummary(firstNonBlank(renderedPayload.getSummary(), basePayload.getSummary()));
        basePayload.setDescription(firstNonBlank(renderedPayload.getDescription(), basePayload.getDescription()));
        basePayload.setCoverUrl(firstNonBlank(renderedPayload.getCoverUrl(), basePayload.getCoverUrl()));
        basePayload.setIconUrl(firstNonBlank(renderedPayload.getIconUrl(), basePayload.getIconUrl()));
        if (basePayload.getScreenshotUrls().isEmpty() && !renderedPayload.getScreenshotUrls().isEmpty())
        {
            basePayload.setScreenshotUrls(renderedPayload.getScreenshotUrls());
        }
        basePayload.setTagText(firstNonBlank(renderedPayload.getTagText(), basePayload.getTagText()));
        basePayload.setDeveloperName(firstNonBlank(renderedPayload.getDeveloperName(), basePayload.getDeveloperName()));
        basePayload.setPublisherName(firstNonBlank(renderedPayload.getPublisherName(), basePayload.getPublisherName()));
        basePayload.setPlatformText(firstNonBlank(renderedPayload.getPlatformText(), basePayload.getPlatformText()));
        basePayload.setLanguageText(firstNonBlank(renderedPayload.getLanguageText(), basePayload.getLanguageText()));
        basePayload.setPublishYear(firstNonBlank(renderedPayload.getPublishYear(), basePayload.getPublishYear()));
        basePayload.setGameTypeText(firstNonBlank(renderedPayload.getGameTypeText(), basePayload.getGameTypeText()));
        basePayload.setSystemRequirementText(firstNonBlank(renderedPayload.getSystemRequirementText(), basePayload.getSystemRequirementText()));
        basePayload.setTechSpecText(firstNonBlank(renderedPayload.getTechSpecText(), basePayload.getTechSpecText()));
        basePayload.setScoreValue(renderedPayload.getScoreValue() != null ? renderedPayload.getScoreValue() : basePayload.getScoreValue());
        basePayload.setInitialVersionName(firstNonBlank(renderedPayload.getInitialVersionName(), basePayload.getInitialVersionName()));
        basePayload.setInitialVersionCode(firstNonBlank(renderedPayload.getInitialVersionCode(), basePayload.getInitialVersionCode()));
        basePayload.setInitialFileSizeText(firstNonBlank(renderedPayload.getInitialFileSizeText(), basePayload.getInitialFileSizeText()));
        basePayload.setPrimaryDownloadUrl(firstNonBlank(renderedPayload.getPrimaryDownloadUrl(), basePayload.getPrimaryDownloadUrl()));
        basePayload.setPrimaryExtractCode(firstNonBlank(sanitizeExtractCode(renderedPayload.getPrimaryExtractCode()), sanitizeExtractCode(basePayload.getPrimaryExtractCode())));
        basePayload.setPrimaryDownloadProvider(firstNonBlank(renderedPayload.getPrimaryDownloadProvider(), basePayload.getPrimaryDownloadProvider()));
        basePayload.setParserName(firstNonBlank(renderedPayload.getParserName(), basePayload.getParserName()));
        basePayload.setParserNote(firstNonBlank(renderedPayload.getParserNote(), basePayload.getParserNote()));
        return basePayload;
    }

    private void applySiteSpecificFixes(String siteCode, String detailUrl, GkScrapePayload payload, String html, String text)
    {
        if ("touchgal".equalsIgnoreCase(siteCode))
        {
            applyTouchgalMetadataStable(detailUrl, payload, html);
            payload.setGameTypeText(firstNonBlank(payload.getGameTypeText(), "Galgame"));
            if (StringUtils.isBlank(payload.getLanguageText()) && StringUtils.contains(text, "官方简体中文"))
            {
                payload.setLanguageText("简体中文");
            }
            if (StringUtils.isBlank(payload.getPrimaryDownloadProvider()) && StringUtils.isNotBlank(payload.getPrimaryDownloadUrl()))
            {
                payload.setPrimaryDownloadProvider(firstNonBlank(inferProvider(payload.getPrimaryDownloadUrl()), "TouchGal Resource Disk"));
            }
            payload.setPrimaryExtractCode(sanitizeExtractCode(payload.getPrimaryExtractCode()));
            if (looksLikeNoiseVersion(payload.getInitialVersionName()))
            {
                payload.setInitialVersionName(null);
                payload.setInitialVersionCode(null);
            }
            if (looksLikeNoiseSize(payload.getInitialFileSizeText()))
            {
                payload.setInitialFileSizeText(null);
            }
            return;
        }

        if ("vigame".equalsIgnoreCase(siteCode))
        {
            applyVigameMetadata(detailUrl, payload, html, text);
            return;
        }

        if ("steambk".equalsIgnoreCase(siteCode))
        {
            applySteambkMetadataStable(detailUrl, payload, html, text);
            return;
        }

        if ("ycyshe".equalsIgnoreCase(siteCode))
        {
            applyYcysheMetadataStable(detailUrl, payload, html, text);
        }
    }
    private void applySectionDescription(GkScrapePayload payload, String text, String... headings)
    {
        String introduction = extractSection(text, headings);
        if (StringUtils.isBlank(introduction))
        {
            return;
        }
        payload.setDescription(cleanDescription(introduction));
        payload.setSummary(cleanSummary(extractFirstParagraph(introduction)));
    }

    private void applyVersionLineInfo(GkScrapePayload payload, String text, String marker)
    {
        String versionLine = extractVersionLine(text, marker);
        if (StringUtils.isBlank(versionLine))
        {
            return;
        }

        String version = extractVersion(versionLine);
        if (StringUtils.isNotBlank(version))
        {
            payload.setInitialVersionName(version);
            payload.setInitialVersionCode(version);
        }

        String size = extractSize(versionLine);
        if (StringUtils.isNotBlank(size))
        {
            payload.setInitialFileSizeText(size);
        }

        if (StringUtils.isBlank(payload.getLanguageText()))
        {
            String language = detectLanguage(versionLine);
            if (StringUtils.isNotBlank(language))
            {
                payload.setLanguageText(language);
            }
        }
    }

    private void applyVigameMetadata(String detailUrl, GkScrapePayload payload, String html, String text)
    {
        String articleHtml = extractHtmlBetween(html, "<div data-nav=\"posts\"", "<div class=\"pay-box");
        String introHtml = extractFirstParagraphHtml(articleHtml);
        String introText = normalizeGameIntroduction(stripHtml(introHtml));
        if (StringUtils.isNotBlank(introText))
        {
            payload.setDescription(cleanDescription(introText));
            payload.setSummary(cleanSummary(introText));
        }

        String coverUrl = extractFirstSectionImage(detailUrl, articleHtml);
        if (StringUtils.isNotBlank(coverUrl))
        {
            payload.setCoverUrl(coverUrl);
            payload.setIconUrl(firstNonBlank(payload.getIconUrl(), coverUrl));
        }

        String screenshotBlock = extractHtmlBetween(articleHtml, introHtml, "<p style=\"color: red;\"");
        List<String> screenshots = extractSectionImages(detailUrl, screenshotBlock, payload.getCoverUrl(), 8);
        if (!screenshots.isEmpty())
        {
            payload.setScreenshotUrls(filterScreenshotUrlsBySite("vigame", payload.getCoverUrl(), screenshots));
        }

        String metaLine = extractHtmlParagraphContaining(articleHtml, "Build.");
        applyVersionLineInfoFromText(payload, stripHtml(metaLine));
        if (StringUtils.isBlank(payload.getLanguageText()) && StringUtils.contains(text, "官方简体中文"))
        {
            payload.setLanguageText("简体中文");
        }
        if (StringUtils.isBlank(payload.getPlatformText()))
        {
            payload.setPlatformText("Windows");
        }
        if (StringUtils.isBlank(payload.getGameTypeText()) && StringUtils.contains(text, "鍓ф儏浜掑姩"))
        {
            payload.setGameTypeText("鍓ф儏浜掑姩");
        }

        payload.setTagText("PC游戏");

        payload.setTagText("PC\u6e38\u620f");
        DownloadInfo info = extractVigameDownloadInfo(detailUrl, html, text);
        applyDownloadInfo(payload, info, "Vigame");
    }

    private void applyYcysheMetadataResolved(String detailUrl, GkScrapePayload payload, String html, String text)
    {
        String introHtml = extractHtmlSectionByHeading(html, new String[] {"游戏简介", "游戏介绍"}, new String[] {"系统需求", "游戏视频", "游戏截图"});
        String introText = normalizeGameIntroductionResolved(firstNonBlank(stripHtml(introHtml), extractMetaGameIntroductionResolved(html)));
        if (StringUtils.isNotBlank(introText))
        {
            payload.setDescription(cleanDescription(introText));
            payload.setSummary(cleanSummary(extractFirstParagraph(introText)));
        }

        String coverUrl = firstNonBlank(payload.getCoverUrl(), extractFirstSectionImage(detailUrl, introHtml));
        if (!isYcysheGameCoverImage(StringUtils.defaultString(coverUrl).toLowerCase(Locale.ROOT)))
        {
            coverUrl = firstNonBlank(findFirstSteamAssetImage(detailUrl, html), coverUrl);
        }
        if (StringUtils.isNotBlank(coverUrl) && isYcysheGameCoverImage(coverUrl.toLowerCase(Locale.ROOT)))
        {
            payload.setCoverUrl(coverUrl);
            payload.setIconUrl(firstNonBlank(payload.getIconUrl(), coverUrl));
        }

        String screenshotHtml = extractHtmlSectionByHeading(html, new String[] {"游戏截图"}, new String[] {"版本介绍", "游戏视频", "系统需求", "猜你喜欢"});
        List<String> screenshots = extractSectionImages(detailUrl, screenshotHtml, payload.getCoverUrl(), 8);
        if (screenshots.isEmpty())
        {
            screenshots = collectImages(detailUrl, html, payload.getCoverUrl());
        }
        if (!screenshots.isEmpty())
        {
            payload.setScreenshotUrls(filterScreenshotUrlsBySite("ycyshe", payload.getCoverUrl(), screenshots));
        }
        normalizeYcysheMedia(detailUrl, html, payload);

        String versionText = stripHtml(extractHtmlSectionByHeading(html, new String[] {"版本介绍"}, new String[] {"游戏视频", "游戏截图", "猜你喜欢"}));
        applyVersionLineInfoFromText(payload, versionText);
        if (StringUtils.isBlank(payload.getPlatformText()))
        {
            payload.setPlatformText("Windows / PC");
        }
        else if (StringUtils.containsIgnoreCase(payload.getPlatformText(), "windows")
            || StringUtils.containsIgnoreCase(payload.getPlatformText(), "pc"))
        {
            payload.setPlatformText("Windows / PC");
        }

        DownloadInfo info = extractYcysheDownloadInfo(detailUrl, html, text);
        applyDownloadInfo(payload, info, "游戏仓库社");
    }

    private void applyYcysheMetadata(String detailUrl, GkScrapePayload payload, String html, String text)
    {
        String introHtml = extractHtmlSectionByHeading(html, new String[] {"游戏介绍"}, new String[] {"系统需求", "游戏视频", "游戏截图"});
        String introText = normalizeGameIntroduction(firstNonBlank(stripHtml(introHtml), extractMetaGameIntroduction(html)));
        if (StringUtils.isNotBlank(introText))
        {
            payload.setDescription(cleanDescription(introText));
            payload.setSummary(cleanSummary(extractFirstParagraph(introText)));
        }

        String coverUrl = firstNonBlank(payload.getCoverUrl(), extractFirstSectionImage(detailUrl, introHtml));
        if (StringUtils.isNotBlank(coverUrl))
        {
            payload.setCoverUrl(coverUrl);
            payload.setIconUrl(firstNonBlank(payload.getIconUrl(), coverUrl));
        }

        String screenshotHtml = extractHtmlSectionByHeading(html, new String[] {"游戏截图"}, new String[] {"版本介绍", "游戏视频", "系统需求", "猜你喜欢"});
        List<String> screenshots = extractSectionImages(detailUrl, screenshotHtml, payload.getCoverUrl(), 8);
        if (!screenshots.isEmpty())
        {
            payload.setScreenshotUrls(filterScreenshotUrlsBySite("ycyshe", payload.getCoverUrl(), screenshots));
        }

        String versionText = stripHtml(extractHtmlSectionByHeading(html, new String[] {"版本介绍"}, new String[] {"游戏视频", "游戏截图", "猜你喜欢"}));
        applyVersionLineInfoFromText(payload, versionText);
        payload.setPlatformText("Windows / PC");

        DownloadInfo info = extractYcysheDownloadInfo(detailUrl, html, text);
        applyDownloadInfo(payload, info, "游戏仓库社");
    }

    private void applySteambkMetadataResolved(String detailUrl, GkScrapePayload payload, String html, String text)
    {
        String introHtml = extractHtmlSectionByHeading(html, new String[] {"游戏简介", "游戏介绍"}, new String[] {"关于游戏", "配置要求", "游戏截图"});
        String introText = normalizeGameIntroductionResolved(firstNonBlank(stripHtml(introHtml), extractMetaGameIntroductionResolved(html)));
        if (StringUtils.isNotBlank(introText))
        {
            payload.setDescription(cleanDescription(introText));
            payload.setSummary(cleanSummary(extractFirstParagraph(introText)));
        }

        String coverUrl = firstNonBlank(findFirstSteamAssetImage(detailUrl, html), payload.getCoverUrl());
        if (StringUtils.isNotBlank(coverUrl))
        {
            payload.setCoverUrl(coverUrl);
            payload.setIconUrl(firstNonBlank(payload.getIconUrl(), coverUrl));
        }

        String screenshotHtml = extractHtmlSectionByHeading(html, new String[] {"游戏截图"}, new String[] {"版本介绍", "配置要求", "猜你喜欢", "资源下载"});
        List<String> screenshots = extractSectionImages(detailUrl, screenshotHtml, payload.getCoverUrl(), 10);
        if (!screenshots.isEmpty())
        {
            payload.setScreenshotUrls(filterScreenshotUrlsBySite("steambk", payload.getCoverUrl(), screenshots));
        }

        String metaText = stripHtml(extractHtmlBetween(html, "<div class=\"article-custom-metas", "</div>"));
        applyVersionLineInfoFromText(payload, metaText);
        if (payload.getScoreValue() == null)
        {
            payload.setScoreValue(firstNonBlankScore(extractScoreFromMetaText(metaText), mapReviewScore(text)));
        }
        payload.setGameTypeText(firstNonBlank(extractSteambkCategories(html), payload.getGameTypeText()));
        if (StringUtils.isBlank(payload.getPlatformText()))
        {
            payload.setPlatformText("Windows");
        }

        DownloadInfo info = extractSteambkDownloadInfo(detailUrl, html, text);
        applyDownloadInfo(payload, info, "SteamBK");
    }

    private void applySteambkMetadata(String detailUrl, GkScrapePayload payload, String html, String text)
    {
        String introHtml = extractHtmlSectionByHeading(html, new String[] {"游戏介绍"}, new String[] {"关于游戏", "配置要求", "游戏截图"});
        String introText = normalizeGameIntroduction(firstNonBlank(stripHtml(introHtml), extractMetaGameIntroduction(html)));
        if (StringUtils.isNotBlank(introText))
        {
            payload.setDescription(cleanDescription(introText));
            payload.setSummary(cleanSummary(extractFirstParagraph(introText)));
        }

        String coverUrl = firstNonBlank(findFirstSteamAssetImage(detailUrl, html), payload.getCoverUrl());
        if (StringUtils.isNotBlank(coverUrl))
        {
            payload.setCoverUrl(coverUrl);
            payload.setIconUrl(firstNonBlank(payload.getIconUrl(), coverUrl));
        }

        String screenshotHtml = extractHtmlSectionByHeading(html, new String[] {"游戏截图"}, new String[] {"版本介绍", "配置要求", "猜你喜欢", "资源下载"});
        List<String> screenshots = extractSectionImages(detailUrl, screenshotHtml, payload.getCoverUrl(), 10);
        if (!screenshots.isEmpty())
        {
            payload.setScreenshotUrls(filterScreenshotUrlsBySite("steambk", payload.getCoverUrl(), screenshots));
        }

        String metaText = stripHtml(extractHtmlBetween(html, "<div class=\"article-custom-metas", "</div>"));
        applyVersionLineInfoFromText(payload, metaText);
        if (payload.getScoreValue() == null)
        {
            payload.setScoreValue(firstNonBlankScore(extractScoreFromMetaText(metaText), mapReviewScore(text)));
        }
        payload.setGameTypeText(firstNonBlank(extractSteambkCategories(html), payload.getGameTypeText()));
        if (StringUtils.isBlank(payload.getPlatformText()))
        {
            payload.setPlatformText("Windows");
        }

        DownloadInfo info = extractSteambkDownloadInfo(detailUrl, html, text);
        applyDownloadInfo(payload, info, "SteamBK");
    }

    private void applyDownloadInfo(GkScrapePayload payload, DownloadInfo info, String defaultProvider)
    {
        if (info == null)
        {
            return;
        }
        payload.setPrimaryDownloadUrl(firstNonBlank(info.url, payload.getPrimaryDownloadUrl()));
        payload.setPrimaryExtractCode(firstNonBlank(sanitizeExtractCode(info.extractCode), sanitizeExtractCode(payload.getPrimaryExtractCode())));
        payload.setPrimaryDownloadProvider(firstNonBlank(info.provider, payload.getPrimaryDownloadProvider(), defaultProvider));
    }

    private void applyVersionLineInfoFromText(GkScrapePayload payload, String text)
    {
        if (StringUtils.isBlank(text))
        {
            return;
        }
        String version = extractVersion(text);
        if (StringUtils.isNotBlank(version) && !looksLikeNoiseVersion(version))
        {
            payload.setInitialVersionName(version);
            payload.setInitialVersionCode(version);
        }

        String size = extractSize(text);
        if (StringUtils.isNotBlank(size) && !looksLikeNoiseSize(size))
        {
            payload.setInitialFileSizeText(size);
        }

        if (StringUtils.isBlank(payload.getLanguageText()))
        {
            String language = detectLanguage(text);
            if (StringUtils.isNotBlank(language))
            {
                payload.setLanguageText(language);
            }
        }
    }

    private String extractHtmlSectionByHeading(String html, String[] startHeadings, String[] stopHeadings)
    {
        if (StringUtils.isBlank(html) || startHeadings == null || startHeadings.length == 0)
        {
            return null;
        }
        int headingEnd = -1;
        for (String heading : startHeadings)
        {
            if (StringUtils.isBlank(heading))
            {
                continue;
            }
            Pattern pattern = Pattern.compile("(?is)<h[1-6][^>]*>\\s*(?:<[^>]+>\\s*)*" + Pattern.quote(heading) + "(?:\\s*</[^>]+>)*\\s*</h[1-6]>");
            Matcher matcher = pattern.matcher(html);
            if (matcher.find())
            {
                headingEnd = matcher.end();
                break;
            }
        }
        if (headingEnd < 0)
        {
            return null;
        }

        int end = html.length();
        if (stopHeadings != null)
        {
            String rest = html.substring(headingEnd);
            for (String stopHeading : stopHeadings)
            {
                if (StringUtils.isBlank(stopHeading))
                {
                    continue;
                }
                Pattern stopPattern = Pattern.compile("(?is)<h[1-6][^>]*>\\s*(?:<[^>]+>\\s*)*" + Pattern.quote(stopHeading) + "(?:\\s*</[^>]+>)*\\s*</h[1-6]>");
                Matcher stopMatcher = stopPattern.matcher(rest);
                if (stopMatcher.find())
                {
                    int candidate = headingEnd + stopMatcher.start();
                    if (candidate > headingEnd && candidate < end)
                    {
                        end = candidate;
                    }
                }
            }
        }
        if (end <= headingEnd)
        {
            return null;
        }
        return html.substring(headingEnd, end);
    }

    private String extractHtmlBetween(String html, String startMarker, String endMarker)
    {
        if (StringUtils.isBlank(html) || StringUtils.isBlank(startMarker))
        {
            return null;
        }
        int start = html.indexOf(startMarker);
        if (start < 0)
        {
            return null;
        }
        int from = start + startMarker.length();
        int end = StringUtils.isBlank(endMarker) ? html.length() : html.indexOf(endMarker, from);
        if (end < 0)
        {
            end = html.length();
        }
        if (end <= from)
        {
            return null;
        }
        return html.substring(from, end);
    }

    private String extractFirstParagraphHtml(String html)
    {
        if (StringUtils.isBlank(html))
        {
            return null;
        }
        Matcher matcher = Pattern.compile("(?is)<p[^>]*>.*?</p>").matcher(html);
        while (matcher.find())
        {
            String candidate = matcher.group();
            String text = stripHtml(candidate);
            if (StringUtils.isNotBlank(text) && text.length() > 12)
            {
                return candidate;
            }
        }
        return null;
    }

    private String extractHtmlParagraphContaining(String html, String keyword)
    {
        if (StringUtils.isBlank(html) || StringUtils.isBlank(keyword))
        {
            return null;
        }
        Matcher matcher = Pattern.compile("(?is)<p[^>]*>.*?</p>").matcher(html);
        while (matcher.find())
        {
            String candidate = matcher.group();
            if (StringUtils.containsIgnoreCase(stripHtml(candidate), keyword))
            {
                return candidate;
            }
        }
        return null;
    }

    private String extractFirstSectionImage(String detailUrl, String html)
    {
        List<String> images = extractSectionImages(detailUrl, html, null, 1);
        return images.isEmpty() ? null : images.get(0);
    }

    private List<String> extractSectionImages(String detailUrl, String html, String coverUrl, int limit)
    {
        Set<String> urls = new LinkedHashSet<String>();
        if (StringUtils.isBlank(html))
        {
            return new ArrayList<String>();
        }
        Matcher matcher = Pattern.compile("(?is)<img\\b[^>]*>").matcher(html);
        while (matcher.find())
        {
            String url = extractImageUrlFromTag(detailUrl, matcher.group());
            if (!isUsefulImage(url))
            {
                continue;
            }
            if (StringUtils.isNotBlank(coverUrl) && StringUtils.equalsIgnoreCase(url, coverUrl))
            {
                continue;
            }
            urls.add(url);
            if (urls.size() >= limit)
            {
                break;
            }
        }
        return new ArrayList<String>(urls);
    }

    private String extractImageUrlFromTag(String detailUrl, String tagHtml)
    {
        if (StringUtils.isBlank(tagHtml))
        {
            return null;
        }
        for (String attr : new String[] {"data-full-url", "data-src", "src"})
        {
            Matcher matcher = Pattern.compile("(?is)" + attr + "=[\"']([^\"']+)[\"']").matcher(tagHtml);
            if (matcher.find())
            {
                String normalized = normalizeUrl(detailUrl, matcher.group(1));
                if (StringUtils.isNotBlank(normalized))
                {
                    return normalized;
                }
            }
        }
        return null;
    }

    private BigDecimal extractScoreFromMetaText(String text)
    {
        if (StringUtils.isBlank(text))
        {
            return null;
        }
        Matcher matcher = Pattern.compile("游戏评价\\s*[:：]\\s*([^\\n]+)").matcher(text);
        if (matcher.find())
        {
            return mapReviewScore(matcher.group(1));
        }
        return null;
    }

    private BigDecimal firstNonBlankScore(BigDecimal... values)
    {
        for (BigDecimal value : values)
        {
            if (value != null)
            {
                return value;
            }
        }
        return null;
    }

    private String extractSteambkCategories(String html)
    {
        if (StringUtils.isBlank(html))
        {
            return null;
        }
        Matcher matcher = Pattern.compile("(?is)<span class=\"item item-cats\"[^>]*>.*?</span>").matcher(html);
        if (!matcher.find())
        {
            return null;
        }
        String raw = stripHtml(matcher.group());
        raw = raw.replace("PC游戏", "").replace("·", "/").replace("分类", "").trim();
        raw = raw.replaceAll("\\s*/\\s*", " / ").replaceAll("^/+|/+$", "").trim();
        return StringUtils.isBlank(raw) ? null : raw;
    }
    private String extractVersionLine(String text, String marker)
    {
        if (StringUtils.isBlank(text) || StringUtils.isBlank(marker))
        {
            return null;
        }
        int markerIndex = text.indexOf(marker);
        if (markerIndex < 0)
        {
            return null;
        }
        String rest = text.substring(markerIndex + marker.length()).trim();
        for (String line : rest.split("\\r?\\n"))
        {
            String value = StringUtils.trimToEmpty(line);
            if (StringUtils.isBlank(value))
            {
                continue;
            }
            if (StringUtils.contains(value, "??") || VERSION_PATTERN.matcher(value).find())
            {
                return value;
            }
        }
        return null;
    }

    private void applyTouchgalMetadata(String detailUrl, GkScrapePayload payload, String html)
    {
        String introduction = extractTouchgalBestIntroductionStable(html);
        if (StringUtils.isNotBlank(introduction))
        {
            payload.setDescription(cleanDescription(introduction));
            payload.setSummary(cleanSummary(extractFirstParagraph(introduction)));
        }

        List<String> screenshots = extractTouchgalScreenshots(html);
        if (!screenshots.isEmpty())
        {
            payload.setScreenshotUrls(screenshots);
        }

        applyTouchgalOfficialResourceFromApi(html, payload);

        String officialDownloadUrl = extractTouchgalOfficialDownloadUrl(detailUrl, html);
        if (StringUtils.isNotBlank(officialDownloadUrl))
        {
            payload.setPrimaryDownloadUrl(officialDownloadUrl);
            payload.setPrimaryDownloadProvider("TouchGal Resource Disk");
            payload.setPrimaryExtractCode(null);
        }

        String officialSize = extractTouchgalOfficialSize(html);
        if (StringUtils.isNotBlank(officialSize))
        {
            payload.setInitialFileSizeText(normalizeSize(officialSize));
        }
    }

    private void applyTouchgalOfficialResourceFromApi(String html, GkScrapePayload payload)
    {
        Long patchId = extractTouchgalPatchId(html);
        if (patchId == null)
        {
            return;
        }

        String response = fetchHtml(TOUCHGAL_BASE_URL + "/api/patch/resource?patchId=" + patchId);
        if (StringUtils.isBlank(response))
        {
            return;
        }

        JSONArray resources = JSON.parseArray(response);
        if (resources == null || resources.isEmpty())
        {
            return;
        }

        for (int i = 0; i < resources.size(); i++)
        {
            JSONObject resource = resources.getJSONObject(i);
            if (resource == null)
            {
                continue;
            }
            if (!"galgame".equalsIgnoreCase(resource.getString("section")))
            {
                continue;
            }

            JSONArray links = resource.getJSONArray("links");
            if (links == null || links.isEmpty())
            {
                continue;
            }

            Integer userId = resource.getInteger("userId");

            for (int j = 0; j < links.size(); j++)
            {
                JSONObject link = links.getJSONObject(j);
                if (link == null)
                {
                    continue;
                }

                String storage = StringUtils.trimToEmpty(link.getString("storage"));
                boolean isOfficial = "touchgal".equalsIgnoreCase(storage) || Integer.valueOf(1).equals(userId);
                if (!isOfficial)
                {
                    continue;
                }

                String content = StringUtils.trimToNull(link.getString("content"));
                if (!isDownloadCandidate(content, content))
                {
                    continue;
                }

                payload.setPrimaryDownloadUrl(content);
                payload.setPrimaryDownloadProvider("TouchGal Resource Disk");
                payload.setPrimaryExtractCode(sanitizeExtractCode(link.getString("code")));
                String officialSize = normalizeSize(link.getString("size"));
                if (StringUtils.isNotBlank(officialSize))
                {
                    payload.setInitialFileSizeText(officialSize);
                }
                return;
            }
        }
    }

    private Long extractTouchgalPatchId(String html)
    {
        Matcher matcher = TOUCHGAL_PATCH_ID_ESCAPED_PATTERN.matcher(html);
        if (matcher.find())
        {
            return Long.valueOf(matcher.group(1));
        }

        matcher = TOUCHGAL_PATCH_ID_RAW_PATTERN.matcher(html);
        if (matcher.find())
        {
            return Long.valueOf(matcher.group(1));
        }
        return null;
    }

    private String extractTouchgalIntroduction(String html)
    {
        String markdown = extractTouchgalIntroductionMarkdown(html);
        if (StringUtils.isBlank(markdown))
        {
            return null;
        }

        String content = markdown.replace("\r\n", "\n");
        content = removeHeading(content, "## ????");
        int stop = firstPositiveIndex(content.indexOf("## ????"), content.indexOf("## PV"), content.indexOf("## ????"));
        if (stop > 0)
        {
            content = content.substring(0, stop);
        }
        content = content.replaceAll("!\\[[^\\]]*\\]\\((https?://[^)]+)\\)", "");
        content = content.replaceAll("::kun-[^\\n]+", "");
        return content.trim();
    }

    private String extractTouchgalMetaIntroduction(String html)
    {
        if (StringUtils.isBlank(html))
        {
            return null;
        }

        Matcher matcher = Pattern.compile(
            "(?is)<meta[^>]+(?:name|property)=[\"'](?:description|og:description|twitter:description)[\"'][^>]+content=[\"'](.*?)[\"'][^>]*>")
            .matcher(html);
        if (!matcher.find())
        {
            return null;
        }

        String value = HtmlUtils.htmlUnescape(StringUtils.defaultString(matcher.group(1)))
            .replace("\\n", "\n")
            .replace("\\\"", "\"")
            .trim();
        return StringUtils.trimToNull(value);
    }

    private List<String> extractTouchgalScreenshots(String html)
    {
        Set<String> urls = new LinkedHashSet<String>();
        String markdown = extractTouchgalIntroductionMarkdown(html);
        if (StringUtils.isBlank(markdown))
        {
            return new ArrayList<String>();
        }

        Matcher matcher = TOUCHGAL_MARKDOWN_IMAGE_PATTERN.matcher(markdown);
        while (matcher.find())
        {
            String url = matcher.group(1);
            if (StringUtils.isNotBlank(url) && isUsefulImage(url) && !url.contains("favicon"))
            {
                urls.add(url.trim());
            }
        }
        return new ArrayList<String>(urls);
    }

    private String extractTouchgalIntroductionMarkdown(String html)
    {
        Matcher matcher = TOUCHGAL_INTRO_PATTERN.matcher(html);
        if (!matcher.find())
        {
            return null;
        }
        return decodeEmbeddedJsonString(matcher.group(1));
    }

    private String decodeEmbeddedJsonString(String raw)
    {
        if (StringUtils.isBlank(raw))
        {
            return null;
        }
        try
        {
            return JSON.parseObject("{\"value\":\"" + raw + "\"}").getString("value");
        }
        catch (Exception e)
        {
            return raw.replace("\\n", "\n").replace("\\r", "\r").replace("\\\"", "\"");
        }
    }

    private String extractFirstParagraph(String text)
    {
        if (StringUtils.isBlank(text))
        {
            return null;
        }
        for (String block : text.split("\\n\\s*\\n"))
        {
            String value = StringUtils.trimToEmpty(block);
            if (StringUtils.isNotBlank(value))
            {
                return value;
            }
        }
        return StringUtils.trimToNull(text);
    }

    private String removeHeading(String text, String heading)
    {
        String value = StringUtils.defaultString(text).trim();
        value = value.replaceFirst("^#+\\s*" + Pattern.quote(heading.replace("## ", "")) + "\\s*", "");
        return value;
    }

    private int firstPositiveIndex(int... indexes)
    {
        int result = -1;
        for (int index : indexes)
        {
            if (index < 0)
            {
                continue;
            }
            if (result < 0 || index < result)
            {
                result = index;
            }
        }
        return result;
    }

    private String extractTouchgalOfficialDownloadUrl(String detailUrl, String html)
    {
        Matcher directMatcher = TOUCHGAL_PRIMARY_LINK_PATTERN.matcher(html);
        if (directMatcher.find())
        {
            return directMatcher.group();
        }

        Matcher linkMatcher = LINK_PATTERN.matcher(html);
        while (linkMatcher.find())
        {
            String anchorText = stripHtml(linkMatcher.group(2));
            if (!StringUtils.contains(anchorText, "pan.touchgal.net"))
            {
                continue;
            }
            return resolveDownloadUrl(detailUrl, linkMatcher.group(1), anchorText);
        }
        return null;
    }

    private String extractTouchgalOfficialSize(String html)
    {
        Matcher matcher = TOUCHGAL_OFFICIAL_SIZE_PATTERN.matcher(html);
        return matcher.find() ? matcher.group(1) : null;
    }

    private void enrichTouchgalBrowserResource(String detailUrl, GkScrapePayload payload)
    {
        try
        {
            String session = "gk-touchgal-resource-" + System.currentTimeMillis();
            runPlaywrightCommand(session, "open", detailUrl);
            String output = runPlaywrightCommand(
                session,
                "eval",
                buildTouchgalCollectResourceScript(),
                "--raw");
            runPlaywrightCommand(session, "close");

            String json = normalizeCliJson(output);
            if (StringUtils.isBlank(json))
            {
                return;
            }

            JSONObject object = JSON.parseObject(json);
            String downloadUrl = StringUtils.trimToNull(object.getString("downloadUrl"));
            String fileSize = StringUtils.trimToNull(object.getString("fileSize"));

            if (StringUtils.isNotBlank(downloadUrl))
            {
                payload.setPrimaryDownloadUrl(resolveDownloadUrl(detailUrl, downloadUrl, downloadUrl));
                payload.setPrimaryDownloadProvider("TouchGal Resource Disk");
                payload.setPrimaryExtractCode(null);
            }
            if (StringUtils.isNotBlank(fileSize))
            {
                payload.setInitialFileSizeText(normalizeSize(fileSize));
            }
        }
        catch (Exception e)
        {
            return;
        }
    }

    private List<String> filterUsefulImages(List<String> urls)
    {
        Set<String> filtered = new LinkedHashSet<String>();
        if (urls == null)
        {
            return new ArrayList<String>();
        }
        for (String url : urls)
        {
            if (StringUtils.isBlank(url))
            {
                continue;
            }
            if (!isUsefulImage(url) || url.contains("favicon"))
            {
                continue;
            }
            filtered.add(url.trim());
        }
        return new ArrayList<String>(filtered);
    }

    private List<String> filterScreenshotUrlsBySite(String siteCode, String coverUrl, List<String> urls)
    {
        Set<String> filtered = new LinkedHashSet<String>();
        if (urls == null)
        {
            return new ArrayList<String>();
        }
        for (String url : urls)
        {
            if (!isUsefulImage(url))
            {
                continue;
            }
            if (StringUtils.isNotBlank(coverUrl) && StringUtils.equalsIgnoreCase(coverUrl, url))
            {
                continue;
            }
            String lower = StringUtils.defaultString(url).toLowerCase();
            if ("vigame".equalsIgnoreCase(siteCode))
            {
                if (!lower.contains("ss_"))
                {
                    continue;
                }
                if (lower.matches(".*-\\d{2,4}x\\d{2,4}\\.(jpg|jpeg|png|webp)$"))
                {
                    continue;
                }
            }
            else if ("steambk".equalsIgnoreCase(siteCode))
            {
                if (!lower.contains("/store_item_assets/steam/apps/") || !lower.contains("/ss_"))
                {
                    continue;
                }
            }
            else if ("ycyshe".equalsIgnoreCase(siteCode))
            {
                if (!isYcysheGameScreenshot(lower))
                {
                    continue;
                }
            }
            filtered.add(url);
        }
        return new ArrayList<String>(filtered);
    }

    private boolean isYcysheGameCoverImage(String lower)
    {
        if (StringUtils.isBlank(lower) || isSiteChromeImage(lower))
        {
            return false;
        }
        return isSteamStoreAssetImage(lower);
    }

    private boolean isYcysheGameScreenshot(String lower)
    {
        if (!isYcysheGameCoverImage(lower))
        {
            return false;
        }
        return lower.contains("/ss_") && lower.matches(".*\\.1920x1080\\.(jpg|jpeg|png|webp)(?:\\?.*)?$");
    }

    private boolean isSteamStoreAssetImage(String lower)
    {
        return (lower.contains("/store_item_assets/steam/apps/")
            || lower.contains("steamstatic.com/steam/apps/")
            || lower.contains("shared.fastly.steamstatic.com/store_item_assets/steam/apps/")
            || lower.contains("shared.st.dl.eccdnx.com/store_item_assets/steam/apps/")
            || lower.contains("shared.cdn.queniuqe.com/store_item_assets/steam/apps/"))
            && lower.matches(".*\\.(jpg|jpeg|png|webp)(?:\\?.*)?$");
    }

    private boolean isSiteChromeImage(String lowerUrl)
    {
        return StringUtils.isBlank(lowerUrl)
            || lowerUrl.contains("favicon")
            || lowerUrl.contains("/avatar")
            || lowerUrl.contains("logo")
            || lowerUrl.contains("qrcode")
            || lowerUrl.contains("wechat")
            || lowerUrl.contains("weixin")
            || lowerUrl.contains("/qq")
            || lowerUrl.contains("loading")
            || lowerUrl.contains("/ad")
            || lowerUrl.contains("banner");
    }

    private String extractMeta(String html, String key)
    {
        Matcher matcher = Pattern.compile(String.format(META_PATTERN.pattern(), Pattern.quote(key))).matcher(html);
        return matcher.find() ? HtmlUtils.htmlUnescape(matcher.group(1)).trim() : null;
    }

    private String extractTagContent(String html, Pattern pattern)
    {
        Matcher matcher = pattern.matcher(html);
        return matcher.find() ? stripHtml(matcher.group(1)) : null;
    }

    private String toPlainText(String html)
    {
        String text = html.replaceAll("(?is)<script[^>]*>.*?</script>", " ")
            .replaceAll("(?is)<style[^>]*>.*?</style>", " ")
            .replaceAll("(?i)<br\\s*/?>", "\n")
            .replaceAll("(?i)</p>", "\n")
            .replaceAll("(?i)</div>", "\n")
            .replaceAll("(?i)</li>", "\n")
            .replaceAll("(?is)<[^>]+>", " ");
        text = HtmlUtils.htmlUnescape(text);
        text = text.replace('\u00A0', ' ');
        text = text.replaceAll("[\\t\\x0B\\f\\r]+", " ");
        text = text.replaceAll(" *\\n *", "\n");
        text = text.replaceAll("\\n{3,}", "\n\n");
        return text.trim();
    }

    private String stripHtml(String text)
    {
        if (text == null)
        {
            return null;
        }
        return HtmlUtils.htmlUnescape(text.replaceAll("(?is)<[^>]+>", " ").replaceAll("\\s+", " ").trim());
    }

    private String firstNonBlank(String... values)
    {
        for (String value : values)
        {
            if (StringUtils.isNotBlank(value))
            {
                return value.trim();
            }
        }
        return null;
    }

    private String cleanTitle(String title)
    {
        if (StringUtils.isBlank(title))
        {
            return null;
        }
        return HtmlUtils.htmlUnescape(title)
            .replaceAll("(?i)\\s*[-_|]\\s*(SteamBK|Vigame|\\u6e38\\u620f\\u4ed3\\u5e93\\u793e).*$", "")
            .replaceAll("\\s*[|｜].*$", "")
            .replaceAll("\\s+", " ")
            .trim();
    }

    private String cleanTitleSafe(String title)
    {
        if (StringUtils.isBlank(title))
        {
            return null;
        }
        return HtmlUtils.htmlUnescape(stripHtml(title))
            .replaceAll("(?i)\\s*[-_|\\uFF5C]\\s*(SteamBK|Vigame|\\u6e38\\u620f\\u4ed3\\u5e93\\u793e).*$", "")
            .replaceAll("\\s*[|\\uFF5C]\\s*.*$", "")
            .replaceAll("\\s+", " ")
            .trim();
    }

    private String cleanYcysheGameTitle(String title)
    {
        if (StringUtils.isBlank(title))
        {
            return null;
        }
        String value = HtmlUtils.htmlUnescape(stripHtml(title))
            .replaceAll("\\s*[-_]\\s*(?:\\u5f02\\u6b21\\u5143\\u793e|\\u5f02\\u6b21\\u5143|Ycyshe).*$", "")
            .replaceAll("\\s*[|｜]\\s*(?:\\u7f51\\u76d8\\u4e0b\\u8f7d|\\u4e0b\\u8f7d).*$", "")
            .replaceAll("\\s*[_-]\\s*\\u5b98\\u65b9\\u4e2d\\u6587.*$", "")
            .replaceAll("\\s*[_-]\\s*\\u4e2d\\u6587.*$", "")
            .replaceAll("\\s*\\u7eff\\u8272\\u7248.*$", "")
            .replaceAll("\\s*\\u514d\\u5b89\\u88c5.*$", "")
            .replaceAll("\\s+", " ")
            .trim();
        return StringUtils.length(value) > 80 ? value.substring(0, 80).trim() : value;
    }

    private String cleanYcysheGameTitleSafe(String title)
    {
        if (StringUtils.isBlank(title))
        {
            return null;
        }
        String value = HtmlUtils.htmlUnescape(stripHtml(title))
            .replaceAll("\\s*[-_]\\s*(?:\\u5f02\\u6b21\\u5143\\u793e|\\u5f02\\u6b21\\u5143|Ycyshe).*$", "")
            .replaceAll("\\s*[|\\uFF5C]\\s*(?:\\u7f51\\u76d8\\u4e0b\\u8f7d|\\u4e0b\\u8f7d).*$", "")
            .replaceAll("\\s*[_-]\\s*\\u5b98\\u65b9\\u4e2d\\u6587.*$", "")
            .replaceAll("\\s*[_-]\\s*\\u4e2d\\u6587.*$", "")
            .replaceAll("\\s*\\u7eff\\u8272\\u7248.*$", "")
            .replaceAll("\\s*\\u514d\\u5b89\\u88c5.*$", "")
            .replaceAll("\\s+", " ")
            .trim();
        return StringUtils.length(value) > 80 ? value.substring(0, 80).trim() : value;
    }

    private String cleanSteambkGameTitle(String title)
    {
        String value = cleanTitleSafe(title);
        if (StringUtils.isBlank(value))
        {
            return null;
        }
        value = value.replaceFirst("^\\s*(?:\\u66f4\\u65b0|\\u6700\\u65b0)\\s*", "")
            .replaceAll("(?i)\\s*(?:v\\d+(?:\\.\\d+){0,4}|Build\\.?\\s*\\d+).*$", "")
            .replaceAll("\\s*\\u514d\\u5b89\\u88c5.*$", "")
            .replaceAll("\\s*\\u4e2d\\u6587\\u7248\\u4e0b\\u8f7d.*$", "")
            .replaceAll("\\s*\\u4e0b\\u8f7d.*$", "")
            .replaceAll("\\s+", " ")
            .trim();
        return StringUtils.length(value) > 80 ? value.substring(0, 80).trim() : value;
    }

    private String extractSteambkTitleFromText(String text)
    {
        if (StringUtils.isBlank(text))
        {
            return null;
        }
        for (String line : text.split("\\n"))
        {
            String value = StringUtils.trimToEmpty(line);
            if (StringUtils.isBlank(value))
            {
                continue;
            }
            if ((value.contains("\u514d\u5b89\u88c5") || value.matches("(?i).*(?:v\\d|Build\\.?\\s*\\d+).*"))
                && !value.contains("\u6e38\u620f\u7248\u672c")
                && !value.contains("\u7248\u672c\u4fe1\u606f"))
            {
                return value;
            }
        }
        return null;
    }

    private String cleanSummary(String summary)
    {
        if (StringUtils.isBlank(summary))
        {
            return null;
        }
        String value = summary.replaceAll("\\s+", " ").trim();
        return value.length() > 220 ? value.substring(0, 220) : value;
    }

    private String cleanDescription(String description)
    {
        if (StringUtils.isBlank(description))
        {
            return null;
        }
        String value = description.replaceAll("\\n{3,}", "\n\n").trim();
        return value.length() > 4000 ? value.substring(0, 4000) : value;
    }

    private String extractSystemRequirementText(String html, String text)
    {
        String htmlSection = firstNonBlank(
            stripHtml(extractHtmlSectionByHeading(html,
                new String[] {LABEL_SYSTEM_REQUIREMENTS, LABEL_CONFIG_REQUIREMENTS, "\u6700\u4f4e\u914d\u7f6e", "\u63a8\u8350\u914d\u7f6e"},
                new String[] {LABEL_SCREENSHOTS, LABEL_VERSION_NOTE, LABEL_GAME_VIDEO, LABEL_GUESS_LIKE, "\u8d44\u6e90\u4e0b\u8f7d"})),
            extractSection(text, LABEL_SYSTEM_REQUIREMENTS, LABEL_CONFIG_REQUIREMENTS, "\u6700\u4f4e\u914d\u7f6e", "\u63a8\u8350\u914d\u7f6e"));
        if (StringUtils.isBlank(htmlSection))
        {
            return null;
        }
        String value = htmlSection.replaceAll("(?m)^\\s*(\\u7cfb\\u7edf\\u9700\\u6c42|\\u914d\\u7f6e\\u8981\\u6c42)\\s*$", "")
            .replaceAll("\\n{3,}", "\n\n")
            .trim();
        return StringUtils.isBlank(value) ? null : value;
    }

    private String buildTechSpecText(GkScrapePayload payload)
    {
        List<String> specs = new ArrayList<String>();
        addSpecLine(specs, "\u8fd0\u884c\u5e73\u53f0", payload.getPlatformText());
        addSpecLine(specs, "\u652f\u6301\u8bed\u8a00", payload.getLanguageText());
        addSpecLine(specs, "\u53d1\u884c\u65e5\u671f", payload.getPublishYear());
        addSpecLine(specs, "\u5f00\u53d1\u5546", payload.getDeveloperName());
        addSpecLine(specs, "\u53d1\u884c\u5546", payload.getPublisherName());
        addSpecLine(specs, "\u7248\u672c", payload.getInitialVersionName());
        addSpecLine(specs, "\u5927\u5c0f", payload.getInitialFileSizeText());
        return specs.isEmpty() ? null : String.join("\n", specs);
    }

    private void addSpecLine(List<String> specs, String name, String value)
    {
        if (StringUtils.isNotBlank(value))
        {
            specs.add(name + "\uff1a" + value.trim());
        }
    }

    private String normalizeGameIntroductionResolved(String introduction)
    {
        if (StringUtils.isBlank(introduction))
        {
            return null;
        }

        String value = cleanDescription(introduction);
        value = value.replace("open navigation menu TouchGal", "").trim();
        value = value.replaceAll("(?i)^open\\s+navigation\\s+menu\\s*", "").trim();

        String[] stopMarkers = new String[] {
            "名称:", "名称：", "类型:", "类型：", "开发商:", "开发商：",
            "发行商:", "发行商：", "发行日期:", "发行日期：", "平台:", "平台：",
            "语言:", "语言：", "系统需求", "配置要求", "游戏截图", "版本介绍"
        };
        for (String marker : stopMarkers)
        {
            int index = value.indexOf(marker);
            if (index > 24)
            {
                value = value.substring(0, index).trim();
            }
        }

        value = value.replaceFirst("(?s)\\s+(名称|类型|开发商|发行商|发行日期|平台|语言|系统需求|配置要求|游戏截图|版本介绍)\\s*[:：].*$", "").trim();

        value = value.replaceFirst("(?s)\\s*(?:"
            + LABEL_NAME + "|"
            + LABEL_TYPE + "|"
            + LABEL_DEVELOPER + "|"
            + LABEL_PUBLISHER + "|"
            + "\u7cfb\u5217|"
            + LABEL_RELEASE_DATE + "|"
            + LABEL_PLATFORM + "|"
            + LABEL_LANGUAGE
            + ")\\s*[:：].*$", "").trim();
        value = value.replaceAll("\\s{2,}", " ").trim();
        return cleanDescription(value);
    }

    private String extractTouchgalBestIntroduction(String html)
    {
        String[] candidates = new String[] {
            extractTouchgalMetaIntroduction(html),
            extractMetaGameIntroductionResolved(html),
            extractTouchgalIntroduction(html)
        };
        for (String candidate : candidates)
        {
            String normalized = normalizeGameIntroductionResolved(candidate);
            if (StringUtils.isBlank(normalized))
            {
                continue;
            }
            if (StringUtils.containsIgnoreCase(normalized, "open navigation menu"))
            {
                continue;
            }
            if (normalized.length() > 0 && !normalized.startsWith("TouchGal"))
            {
                return normalized;
            }
        }
        return normalizeGameIntroductionResolved(firstNonBlank(candidates));
    }

    private String normalizeGameIntroduction(String introduction)
    {
        if (StringUtils.isBlank(introduction))
        {
            return null;
        }

        String value = cleanDescription(introduction);
        value = value.replace("open navigation menu TouchGal", "").trim();
        value = value.replaceAll("(?i)^open\\s+navigation\\s+menu\\s*", "").trim();

        String[] stopMarkers = new String[] {
            "名称:", "名称：", "类型:", "类型：", "开发商:", "开发商：",
            "发行商:", "发行商：", "发行日期:", "发行日期：", "平台:", "平台：",
            "语言:", "语言：", "系统需求", "配置要求", "游戏截图", "版本介绍"
        };
        for (String marker : stopMarkers)
        {
            int index = value.indexOf(marker);
            if (index > 24)
            {
                value = value.substring(0, index).trim();
            }
        }

        value = value.replaceAll("\\s{2,}", " ").trim();
        return cleanDescription(value);
    }

    private String extractMetaGameIntroductionResolved(String html)
    {
        String metaDescription = extractMeta(html, "description");
        if (StringUtils.isBlank(metaDescription))
        {
            return null;
        }
        String value = HtmlUtils.htmlUnescape(metaDescription).replaceAll("\\s+", " ").trim();
        value = value.replaceFirst("^游戏介绍\\s*", "");
        value = value.replaceFirst("^内容介绍\\s*", "");
        value = value.replaceFirst("^游戏简介\\s*", "");
        int aboutIndex = value.indexOf("关于游戏");
        if (aboutIndex > 20)
        {
            value = value.substring(0, aboutIndex).trim();
        }
        value = value.replaceAll("\\.{3,}$", "").trim();
        return cleanDescription(value);
    }

    private String extractMetaGameIntroduction(String html)
    {
        String metaDescription = extractMeta(html, "description");
        if (StringUtils.isBlank(metaDescription))
        {
            return null;
        }
        String value = HtmlUtils.htmlUnescape(metaDescription).replaceAll("\\s+", " ").trim();
        value = value.replaceFirst("^游戏介绍\\s*", "");
        value = value.replaceFirst("^内容介绍\\s*", "");
        value = value.replaceFirst("^游戏简介\\s*", "");
        int aboutIndex = value.indexOf("关于游戏");
        if (aboutIndex > 20)
        {
            value = value.substring(0, aboutIndex).trim();
        }
        value = value.replaceAll("\\.{3,}$", "").trim();
        return cleanDescription(value);
    }

    private void applyTouchgalMetadataStable(String detailUrl, GkScrapePayload payload, String html)
    {
        String introduction = extractTouchgalBestIntroductionStable(html);
        if (StringUtils.isNotBlank(introduction))
        {
            payload.setDescription(cleanDescription(introduction));
            payload.setSummary(cleanSummary(extractFirstParagraph(introduction)));
        }

        List<String> screenshots = extractTouchgalScreenshots(html);
        if (!screenshots.isEmpty())
        {
            payload.setScreenshotUrls(screenshots);
        }

        applyTouchgalOfficialResourceFromApi(html, payload);

        String officialDownloadUrl = extractTouchgalOfficialDownloadUrl(detailUrl, html);
        if (StringUtils.isNotBlank(officialDownloadUrl))
        {
            payload.setPrimaryDownloadUrl(officialDownloadUrl);
            payload.setPrimaryDownloadProvider("TouchGal Resource Disk");
            payload.setPrimaryExtractCode(null);
        }

        String officialSize = extractTouchgalOfficialSize(html);
        if (StringUtils.isNotBlank(officialSize))
        {
            payload.setInitialFileSizeText(normalizeSize(officialSize));
        }
    }

    private void applyYcysheMetadataStable(String detailUrl, GkScrapePayload payload, String html, String text)
    {
        String introText = normalizeGameIntroductionStable(firstNonBlank(
            extractFirstParagraphAfterHeading(html, LABEL_GAME_DESCRIPTION, LABEL_GAME_SUMMARY),
            extractMetaGameIntroductionStable(html)));
        if (StringUtils.isNotBlank(introText))
        {
            payload.setDescription(cleanDescription(introText));
            payload.setSummary(cleanSummary(extractFirstParagraph(introText)));
        }

        String introHtml = extractHtmlSectionByHeading(html,
            new String[] {LABEL_GAME_SUMMARY, LABEL_GAME_DESCRIPTION},
            new String[] {LABEL_SYSTEM_REQUIREMENTS, LABEL_GAME_VIDEO, LABEL_SCREENSHOTS});
        String coverUrl = firstNonBlank(findFirstSteamAssetImage(detailUrl, html), payload.getCoverUrl(), extractFirstSectionImage(detailUrl, introHtml));
        if (!isYcysheGameCoverImage(StringUtils.defaultString(coverUrl).toLowerCase(Locale.ROOT)))
        {
            coverUrl = null;
        }
        if (StringUtils.isNotBlank(coverUrl))
        {
            payload.setCoverUrl(coverUrl);
            payload.setIconUrl(firstNonBlank(payload.getIconUrl(), coverUrl));
        }

        String screenshotHtml = extractHtmlSectionByHeading(html,
            new String[] {LABEL_SCREENSHOTS},
            new String[] {LABEL_VERSION_NOTE, LABEL_GAME_VIDEO, LABEL_SYSTEM_REQUIREMENTS, LABEL_GUESS_LIKE});
        List<String> screenshots = extractSectionImages(detailUrl, screenshotHtml, payload.getCoverUrl(), 8);
        if (!screenshots.isEmpty())
        {
            payload.setScreenshotUrls(filterScreenshotUrlsBySite("ycyshe", payload.getCoverUrl(), screenshots));
        }

        String versionText = stripHtml(extractHtmlSectionByHeading(html,
            new String[] {LABEL_VERSION_NOTE},
            new String[] {LABEL_GAME_VIDEO, LABEL_SCREENSHOTS, LABEL_GUESS_LIKE}));
        applyVersionLineInfoFromText(payload, versionText);
        if (StringUtils.isBlank(payload.getPlatformText()))
        {
            payload.setPlatformText("Windows");
        }

        DownloadInfo info = extractYcysheDownloadInfo(detailUrl, html, text);
        applyDownloadInfo(payload, info, "\u6e38\u620f\u4ed3\u5e93\u793e");
    }

    private void applySteambkMetadataStable(String detailUrl, GkScrapePayload payload, String html, String text)
    {
        String introText = normalizeGameIntroductionStable(firstNonBlank(
            extractFirstParagraphAfterHeading(html, LABEL_GAME_DESCRIPTION, LABEL_GAME_SUMMARY),
            extractMetaGameIntroductionStable(html)));
        if (StringUtils.isNotBlank(introText))
        {
            payload.setDescription(cleanDescription(introText));
            payload.setSummary(cleanSummary(extractFirstParagraph(introText)));
        }

        String coverUrl = firstNonBlank(findFirstSteamAssetImage(detailUrl, html), payload.getCoverUrl());
        if (StringUtils.isNotBlank(coverUrl))
        {
            payload.setCoverUrl(coverUrl);
            payload.setIconUrl(firstNonBlank(payload.getIconUrl(), coverUrl));
        }

        String screenshotHtml = extractHtmlSectionByHeading(html,
            new String[] {LABEL_SCREENSHOTS},
            new String[] {LABEL_VERSION_NOTE, LABEL_CONFIG_REQUIREMENTS, LABEL_GUESS_LIKE, "\u8d44\u6e90\u4e0b\u8f7d"});
        List<String> screenshots = extractSectionImages(detailUrl, screenshotHtml, payload.getCoverUrl(), 10);
        if (!screenshots.isEmpty())
        {
            payload.setScreenshotUrls(filterScreenshotUrlsBySite("steambk", payload.getCoverUrl(), screenshots));
        }

        String metaText = stripHtml(extractHtmlBetween(html, "<div class=\"article-custom-metas", "</div>"));
        applyVersionLineInfoFromText(payload, metaText);
        if (payload.getScoreValue() == null)
        {
            payload.setScoreValue(firstNonBlankScore(extractScoreFromMetaText(metaText), mapReviewScore(text)));
        }
        payload.setGameTypeText(firstNonBlank(extractSteambkCategories(html), payload.getGameTypeText()));
        if (StringUtils.isBlank(payload.getPlatformText()))
        {
            payload.setPlatformText("Windows");
        }

        DownloadInfo info = extractSteambkDownloadInfo(detailUrl, html, text);
        applyDownloadInfo(payload, info, "SteamBK");
    }

    private String extractTouchgalBestIntroductionStable(String html)
    {
        String[] candidates = new String[] {
            extractTouchgalIntroductionWindow(html),
            extractTouchgalMetadataFromNextData(html),
            extractTouchgalMetaIntroduction(html),
            extractMetaGameIntroductionStable(html),
            extractTouchgalIntroduction(html)
        };
        for (String candidate : candidates)
        {
            String normalized = normalizeGameIntroductionStable(candidate);
            if (StringUtils.isBlank(normalized))
            {
                continue;
            }
            if (StringUtils.containsIgnoreCase(normalized, TOUCHGAL_MENU_TEXT))
            {
                continue;
            }
            if (!normalized.startsWith("TouchGal"))
            {
                return normalized;
            }
        }
        return normalizeGameIntroductionStable(firstNonBlank(candidates));
    }

    private String normalizeGameIntroductionStable(String introduction)
    {
        if (StringUtils.isBlank(introduction))
        {
            return null;
        }

        String value = HtmlUtils.htmlUnescape(StringUtils.defaultString(introduction))
            .replace("\\r\\n", "\n")
            .replace("\\n", "\n")
            .replace("\\\"", "\"");
        value = value.replaceAll("(?is)<[^>]+>", " ");
        value = cleanDescription(value);
        value = truncateAtAny(value, "<link", "<meta", "<script", "</head", "<div", "<nav");
        value = value.replace(TOUCHGAL_MENU_TEXT + " TouchGal", "").trim();
        value = value.replaceAll("(?i)^" + Pattern.quote(TOUCHGAL_MENU_TEXT) + "\\s*", "").trim();
        value = value.replaceFirst("^(?:" + LABEL_GAME_DESCRIPTION + "|" + LABEL_CONTENT_DESCRIPTION + "|" + LABEL_GAME_SUMMARY + ")\\s*", "");
        int gameDescriptionIndex = value.indexOf(LABEL_GAME_DESCRIPTION);
        if (gameDescriptionIndex >= 0)
        {
            value = value.substring(gameDescriptionIndex + LABEL_GAME_DESCRIPTION.length()).trim();
        }
        int gameSummaryIndex = value.indexOf(LABEL_GAME_SUMMARY);
        if (gameSummaryIndex >= 0 && gameSummaryIndex < 8)
        {
            value = value.substring(gameSummaryIndex + LABEL_GAME_SUMMARY.length()).trim();
        }

        String[] stopMarkers = new String[] {
            LABEL_NAME + ":", LABEL_NAME + "：",
            LABEL_TYPE + ":", LABEL_TYPE + "：",
            LABEL_DEVELOPER + ":", LABEL_DEVELOPER + "：",
            LABEL_PUBLISHER + ":", LABEL_PUBLISHER + "：",
            LABEL_RELEASE_DATE + ":", LABEL_RELEASE_DATE + "：",
            LABEL_PLATFORM + ":", LABEL_PLATFORM + "：",
            LABEL_LANGUAGE + ":", LABEL_LANGUAGE + "：",
            LABEL_SYSTEM_REQUIREMENTS,
            LABEL_CONFIG_REQUIREMENTS,
            LABEL_SCREENSHOTS,
            LABEL_VERSION_NOTE,
            LABEL_GAME_VIDEO,
            "\u652f\u6301\u6b63\u7248",
            "\u6240\u5c5e\u4f1a\u793e",
            "\u53d1\u5e03\u65f6\u95f4",
            "\u8d44\u6e90\u66f4\u65b0\u65f6\u95f4",
            "\u53d1\u552e\u65f6\u95f4",
            "VNDB ID",
            "Bangumi",
            "\u6e38\u620f\u522b\u540d"
        };
        for (String marker : stopMarkers)
        {
            int index = value.indexOf(marker);
            if (index > 24)
            {
                value = value.substring(0, index).trim();
            }
        }

        value = value.replaceFirst("(?s)\\s+("
            + LABEL_NAME + "|"
            + LABEL_TYPE + "|"
            + LABEL_DEVELOPER + "|"
            + LABEL_PUBLISHER + "|"
            + LABEL_RELEASE_DATE + "|"
            + LABEL_PLATFORM + "|"
            + LABEL_LANGUAGE + "|"
            + LABEL_SYSTEM_REQUIREMENTS + "|"
            + LABEL_CONFIG_REQUIREMENTS + "|"
            + LABEL_SCREENSHOTS + "|"
            + LABEL_VERSION_NOTE
            + ")\\s*[:：].*$", "").trim();

        value = value.replaceAll("\\s{2,}", " ").trim();
        return cleanDescription(value);
    }

    private String extractTouchgalIntroductionWindow(String html)
    {
        if (StringUtils.isBlank(html))
        {
            return null;
        }
        String text = toPlainText(html);
        if (StringUtils.isBlank(text))
        {
            return null;
        }
        int start = text.indexOf(LABEL_GAME_DESCRIPTION);
        if (start < 0)
        {
            start = text.indexOf(LABEL_GAME_SUMMARY);
        }
        if (start < 0)
        {
            return null;
        }

        String value = text.substring(start);
        value = truncateAtAny(value,
            LABEL_SCREENSHOTS,
            LABEL_GAME_VIDEO,
            "\u652f\u6301\u6b63\u7248",
            "\u6240\u5c5e\u4f1a\u793e",
            "\u53d1\u5e03\u65f6\u95f4",
            "\u8d44\u6e90\u66f4\u65b0\u65f6\u95f4",
            "\u53d1\u552e\u65f6\u95f4",
            "VNDB ID",
            "Bangumi",
            "\u6e38\u620f\u522b\u540d");
        return normalizeGameIntroductionStable(value);
    }

    private String extractMetaGameIntroductionStable(String html)
    {
        String metaDescription = extractMeta(html, "description");
        if (StringUtils.isBlank(metaDescription))
        {
            return null;
        }
        String value = HtmlUtils.htmlUnescape(metaDescription)
            .replace("\\r\\n", "\n")
            .replace("\\n", "\n");
        value = truncateAtAny(value, "<link", "<meta", "<script", "</head", "<div", "<nav");
        value = value.replaceAll("\\s+", " ").trim();
        value = value.replaceFirst("^(?:" + LABEL_GAME_DESCRIPTION + "|" + LABEL_CONTENT_DESCRIPTION + "|" + LABEL_GAME_SUMMARY + ")\\s*", "");
        int aboutIndex = value.indexOf(LABEL_ABOUT_GAME);
        if (aboutIndex > 20)
        {
            value = value.substring(0, aboutIndex).trim();
        }
        value = value.replaceAll("\\.{3,}$", "").trim();
        return cleanDescription(value);
    }

    private String extractTouchgalMetadataFromNextData(String html)
    {
        if (StringUtils.isBlank(html))
        {
            return null;
        }

        Matcher matcher = Pattern.compile("(?s)\\\\\"name\\\\\":\\\\\"description\\\\\",\\\\\"content\\\\\":\\\\\"(.*?)\\\\\"\\}")
            .matcher(html);
        if (!matcher.find())
        {
            return null;
        }

        String raw = matcher.group(1);
        try
        {
            return JSON.parseObject("{\"value\":\"" + raw + "\"}").getString("value");
        }
        catch (Exception ignored)
        {
            return StringUtils.trimToNull(HtmlUtils.htmlUnescape(raw)
                .replace("\\r\\n", "\n")
                .replace("\\n", "\n")
                .replace("\\\"", "\""));
        }
    }

    private String extractFirstParagraphAfterHeading(String html, String... headings)
    {
        if (StringUtils.isBlank(html) || headings == null)
        {
            return null;
        }

        for (String heading : headings)
        {
            if (StringUtils.isBlank(heading))
            {
                continue;
            }
            Matcher matcher = Pattern.compile(
                "(?is)<h[1-6][^>]*>\\s*" + Pattern.quote(heading) + "\\s*</h[1-6]>\\s*(?:<[^>]+>\\s*)*<p[^>]*>(.*?)</p>")
                .matcher(html);
            if (matcher.find())
            {
                String value = normalizeGameIntroductionStable(stripHtml(matcher.group(1)));
                if (StringUtils.isNotBlank(value))
                {
                    return value;
                }
            }
        }
        return null;
    }

    private String truncateAtAny(String value, String... markers)
    {
        if (StringUtils.isBlank(value) || markers == null)
        {
            return value;
        }
        String result = value;
        for (String marker : markers)
        {
            if (StringUtils.isBlank(marker))
            {
                continue;
            }
            int index = result.indexOf(marker);
            if (index > 0)
            {
                result = result.substring(0, index).trim();
            }
        }
        return result;
    }

    private void finalizePayload(String siteCode, String html, String detailUrl, GkScrapePayload payload)
    {
        if (payload == null)
        {
            return;
        }

        if ("touchgal".equalsIgnoreCase(siteCode))
        {
            String introduction = normalizeGameIntroductionStable(firstNonBlank(
                extractTouchgalMetadataFromNextDataStrict(html),
                extractTouchgalMetadataFromNextData(html),
                extractTouchgalMetaIntroduction(html),
                extractMetaGameIntroductionStable(html)));
            if (StringUtils.isNotBlank(introduction))
            {
                payload.setDescription(cleanDescription(introduction));
                payload.setSummary(cleanSummary(extractFirstParagraph(introduction)));
            }
            return;
        }

        if ("ycyshe".equalsIgnoreCase(siteCode))
        {
            String introduction = normalizeGameIntroductionStable(firstNonBlank(
                extractFirstParagraphAfterHeading(html, LABEL_GAME_DESCRIPTION, LABEL_GAME_SUMMARY),
                extractMetaGameIntroductionStable(html)));
            if (StringUtils.isNotBlank(introduction))
            {
                payload.setDescription(cleanDescription(introduction));
                payload.setSummary(cleanSummary(extractFirstParagraph(introduction)));
            }
            normalizeYcysheMedia(detailUrl, html, payload);
            return;
        }

        if ("vigame".equalsIgnoreCase(siteCode))
        {
            String resolvedUrl = firstNonBlank(
                payload.getPrimaryDownloadUrl(),
                extractFirstQuarkUrl(html),
                extractQuarkUrlFromQrServerData(html),
                extractVigameQrDownloadUrl(html));
            if (StringUtils.isNotBlank(resolvedUrl))
            {
                payload.setPrimaryDownloadUrl(resolvedUrl);
                payload.setPrimaryDownloadProvider(firstNonBlank(payload.getPrimaryDownloadProvider(), inferProvider(resolvedUrl), "Quark"));
                payload.setPrimaryExtractCode(sanitizeExtractCode(payload.getPrimaryExtractCode()));
            }
            payload.setPlatformText("Windows / PC");
            payload.setTagText("PC\u6e38\u620f");
            payload.setScreenshotUrls(filterScreenshotUrlsBySite("vigame", payload.getCoverUrl(), payload.getScreenshotUrls()));
            return;
        }

        if ("steambk".equalsIgnoreCase(siteCode))
        {
            String introduction = normalizeGameIntroductionStable(firstNonBlank(
                extractFirstParagraphAfterHeading(html, LABEL_GAME_DESCRIPTION, LABEL_GAME_SUMMARY),
                extractMetaGameIntroductionStable(html)));
            if (StringUtils.isNotBlank(introduction))
            {
                payload.setDescription(cleanDescription(introduction));
                payload.setSummary(cleanSummary(extractFirstParagraph(introduction)));
            }
        }
    }

    private String extractTouchgalMetadataFromNextDataStrict(String html)
    {
        if (StringUtils.isBlank(html))
        {
            return null;
        }

        Matcher matcher = Pattern.compile("(?s)\\\\\"name\\\\\":\\\\\"description\\\\\",\\\\\"content\\\\\":\\\\\"(.*?)\\\\\"\\}\\],\\[")
            .matcher(html);
        if (!matcher.find())
        {
            return null;
        }

        String raw = matcher.group(1);
        try
        {
            return JSON.parseObject("{\"value\":\"" + raw + "\"}").getString("value");
        }
        catch (Exception ignored)
        {
            return StringUtils.trimToNull(HtmlUtils.htmlUnescape(raw)
                .replace("\\r\\n", "\n")
                .replace("\\n", "\n")
                .replace("\\\"", "\""));
        }
    }

    private String findFirstSteamAssetImage(String detailUrl, String html)
    {
        if (StringUtils.isBlank(html))
        {
            return null;
        }
        Matcher matcher = IMG_PATTERN.matcher(html);
        while (matcher.find())
        {
            String normalized = normalizeUrl(detailUrl, matcher.group(1));
            if (StringUtils.isBlank(normalized))
            {
                continue;
            }
            String lower = normalized.toLowerCase();
            if (lower.contains("/store_item_assets/steam/apps/") && !lower.contains("/ss_"))
            {
                return normalized;
            }
        }
        return null;
    }

    private void normalizeYcysheMedia(String detailUrl, String html, GkScrapePayload payload)
    {
        if (payload == null)
        {
            return;
        }
        String cover = payload.getCoverUrl();
        if (!isYcysheGameCoverImage(StringUtils.defaultString(cover).toLowerCase(Locale.ROOT)))
        {
            cover = findFirstSteamAssetImage(detailUrl, html);
        }
        if (StringUtils.isNotBlank(cover)
            && isYcysheGameCoverImage(cover.toLowerCase(Locale.ROOT)))
        {
            payload.setCoverUrl(cover);
            payload.setIconUrl(firstNonBlank(payload.getIconUrl(), cover));
        }
        List<String> screenshots = payload.getScreenshotUrls().isEmpty()
            ? collectImages(detailUrl, html, payload.getCoverUrl())
            : payload.getScreenshotUrls();
        payload.setScreenshotUrls(filterScreenshotUrlsBySite("ycyshe", payload.getCoverUrl(), screenshots));
    }

    private String firstNonBlankLine(String text, int minLength, int maxLength)
    {
        for (String line : text.split("\\n"))
        {
            String value = StringUtils.trimToEmpty(line);
            if (value.length() >= minLength)
            {
                return value.length() > maxLength ? value.substring(0, maxLength) : value;
            }
        }
        return null;
    }

    private String extractSection(String text, String... headings)
    {
        for (String heading : headings)
        {
            int start = text.indexOf(heading);
            if (start < 0)
            {
                continue;
            }
            int from = Math.min(text.length(), start + heading.length());
            String rest = text.substring(from).trim();
            int end = rest.length();
            for (String stop : new String[] {"濞撳憡鍨欓幋顏勬禈", "鐠у嫭绨柧鐐复", "娑撳娴囬崷鏉挎絻", "娑撳娴囬柧鐐复", "闁板秶鐤嗙憰浣圭湴", "閻楀牊婀版禒瀣矝", "鐠у嫭绨拠瀛樻", "閻氭粈缍橀崰婊勵偨"})
            {
                int stopIndex = rest.indexOf(stop);
                if (stopIndex > 0 && stopIndex < end)
                {
                    end = stopIndex;
                }
            }
            String value = rest.substring(0, Math.min(end, 1500)).trim();
            if (StringUtils.isNotBlank(value))
            {
                return value;
            }
        }
        return null;
    }

    private String firstImage(String detailUrl, String html)
    {
        Matcher matcher = IMG_PATTERN.matcher(html);
        while (matcher.find())
        {
            String normalized = normalizeUrl(detailUrl, matcher.group(1));
            if (isUsefulImage(normalized))
            {
                return normalized;
            }
        }
        return null;
    }

    private List<String> collectImages(String detailUrl, String html, String coverUrl)
    {
        Set<String> urls = new LinkedHashSet<String>();
        Matcher matcher = IMG_PATTERN.matcher(html);
        while (matcher.find())
        {
            String normalized = normalizeUrl(detailUrl, matcher.group(1));
            if (!isUsefulImage(normalized))
            {
                continue;
            }
            if (StringUtils.equalsIgnoreCase(normalized, coverUrl))
            {
                continue;
            }
            urls.add(normalized);
            if (urls.size() >= 8)
            {
                break;
            }
        }
        return new ArrayList<String>(urls);
    }

    private boolean isUsefulImage(String url)
    {
        if (StringUtils.isBlank(url))
        {
            return false;
        }
        String lower = url.toLowerCase();
        return !(lower.contains("logo") || lower.contains("avatar") || lower.contains("qrcode")
            || lower.contains("wxp") || lower.contains("user-level") || lower.contains("thumbnail")
            || lower.contains("app%e4%b8%8b%e8%bd%bd") || lower.contains("banner-favicon")
            || lower.contains("137xx65") || lower.contains("kuake.png") || lower.contains("pan-icon")
            || lower.contains("user_t") || lower.contains("final-fantasy")
            || lower.endsWith(".svg"));
    }

    private String normalizeUrl(String baseUrl, String url)
    {
        if (StringUtils.isBlank(url))
        {
            return null;
        }
        String value = url.trim();
        if (value.startsWith("//"))
        {
            return "https:" + value;
        }
        if (value.startsWith("http://") || value.startsWith("https://"))
        {
            return value;
        }
        try
        {
            return new URL(new URL(baseUrl), value).toString();
        }
        catch (MalformedURLException e)
        {
            return value;
        }
    }

    private String extractLabeledValue(String text, String... labels)
    {
        for (String label : labels)
        {
            Matcher matcher = Pattern.compile("(?im)" + Pattern.quote(label) + "\\s*[:?]?\\s*([^\\n]{1,160})").matcher(text);
            if (matcher.find())
            {
                return matcher.group(1).trim();
            }
        }
        return null;
    }

    private String detectPlatform(String text)
    {
        List<String> values = new ArrayList<String>();
        appendIfContains(values, text, "Windows");
        appendIfContains(values, text, "Android");
        appendIfContains(values, text, "iOS");
        appendIfContains(values, text, "Mac");
        appendIfContains(values, text, "Linux");
        appendIfContains(values, text, "PC");
        return values.isEmpty() ? null : StringUtils.join(values, " / ");
    }

    private String detectLanguage(String text)
    {
        List<String> values = new ArrayList<String>();
        appendIfContains(values, text, "简体中文");
        appendIfContains(values, text, "繁体中文");
        appendIfContains(values, text, "中文");
        appendIfContains(values, text, "日文");
        appendIfContains(values, text, "英文");
        appendIfContains(values, text, "多语言");
        return values.isEmpty() ? null : StringUtils.join(values, " / ");
    }

    private String detectGameType(String text)
    {
        List<String> values = new ArrayList<String>();
        appendIfContains(values, text, "Galgame");
        appendIfContains(values, text, "AVG");
        appendIfContains(values, text, "RPG");
        appendIfContains(values, text, "ACT");
        appendIfContains(values, text, "SLG");
        appendIfContains(values, text, "ADV");
        appendIfContains(values, text, "策略");
        appendIfContains(values, text, "角色扮演");
        appendIfContains(values, text, "动作");
        appendIfContains(values, text, "冒险");
        appendIfContains(values, text, "剧情");
        return values.isEmpty() ? null : StringUtils.join(values, " / ");
    }

    private String detectTags(String text)
    {
        List<String> values = new ArrayList<String>();
        appendIfContains(values, text, "电脑游戏");
        appendIfContains(values, text, "手机游戏");
        appendIfContains(values, text, "工具补丁");
        appendIfContains(values, text, "联机游戏");
        appendIfContains(values, text, "Galgame");
        appendIfContains(values, text, "剧情互动");
        appendIfContains(values, text, "汉化资源");
        appendIfContains(values, text, "PC游戏");
        appendIfContains(values, text, "模拟器资源");
        appendIfContains(values, text, "其他");
        return values.isEmpty() ? null : StringUtils.join(values, ",");
    }

    private void appendIfContains(List<String> values, String text, String keyword)
    {
        if (StringUtils.containsIgnoreCase(text, keyword) && !values.contains(keyword))
        {
            values.add(keyword);
        }
    }

    private String extractPublishYear(String text)
    {
        String direct = extractLabeledValue(text, "????", "????", "????", "????", "??");
        if (StringUtils.isNotBlank(direct))
        {
            Matcher matcher = YEAR_PATTERN.matcher(direct);
            if (matcher.find())
            {
                return matcher.group(1);
            }
        }
        Matcher matcher = YEAR_PATTERN.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    private BigDecimal extractScore(String siteCode, String text)
    {
        String direct = extractLabeledValue(text, "????", "????", "????", "??");
        if (StringUtils.isNotBlank(direct))
        {
            Matcher matcher = DECIMAL_PATTERN.matcher(direct);
            if (matcher.find())
            {
                return new BigDecimal(matcher.group(1));
            }
        }
        if ("touchgal".equalsIgnoreCase(siteCode))
        {
            Matcher matcher = Pattern.compile("(\\d(?:\\.\\d)?)\\s*?").matcher(text);
            if (matcher.find())
            {
                return new BigDecimal(matcher.group(1));
            }
        }
        return null;
    }

    private BigDecimal mapReviewScore(String text)
    {
        if (StringUtils.contains(text, "????"))
        {
            return new BigDecimal("9.8");
        }
        if (StringUtils.contains(text, "????"))
        {
            return new BigDecimal("9.5");
        }
        if (StringUtils.contains(text, "????") || StringUtils.contains(text, "??"))
        {
            return new BigDecimal("7.5");
        }
        if (StringUtils.contains(text, "????"))
        {
            return new BigDecimal("5.5");
        }
        if (StringUtils.contains(text, "????"))
        {
            return new BigDecimal("3.5");
        }
        if (StringUtils.contains(text, "????"))
        {
            return new BigDecimal("2.0");
        }
        return null;
    }

    private String extractVersion(String text)
    {
        Matcher matcher = VERSION_PATTERN.matcher(text);
        return matcher.find() ? normalizeVersion(matcher.group()) : null;
    }

    private String normalizeVersion(String text)
    {
        if (StringUtils.isBlank(text))
        {
            return null;
        }
        String value = text.replaceAll("\\s+", " ").trim();
        if (value.length() > 64)
        {
            value = value.substring(0, 64);
        }
        return value;
    }

    private String extractSize(String text)
    {
        Matcher matcher = SIZE_PATTERN.matcher(text);
        return matcher.find() ? cleanFileSize(normalizeSize(matcher.group(1))) : null;
    }

    private String normalizeSize(String text)
    {
        if (StringUtils.isBlank(text))
        {
            return null;
        }
        String value = text.replaceAll("\\s+", "").trim();
        if (value.matches("(?i)\\d+(?:\\.\\d+)?[GMT]"))
        {
            return value + "B";
        }
        return cleanFileSize(value);
    }

    private String cleanFileSize(String text)
    {
        if (StringUtils.isBlank(text))
        {
            return null;
        }
        Matcher matcher = SIZE_PATTERN.matcher(text);
        if (!matcher.find())
        {
            return null;
        }
        String value = matcher.group(1).replaceAll("\\s+", "").trim()
            .replaceAll("(?i)GiB$", "GB")
            .replaceAll("(?i)MiB$", "MB");
        if (value.matches("(?i)\\d+(?:\\.\\d+)?[GMT]"))
        {
            value = value + "B";
        }
        if (!value.matches("(?i)\\d+(?:\\.\\d+)?(?:TB|GB|MB|KB)"))
        {
            return null;
        }
        return value.toUpperCase();
    }

    private DownloadInfo extractDownloadInfo(String siteCode, String detailUrl, String html, String text)
    {
        if ("touchgal".equalsIgnoreCase(siteCode))
        {
            return extractByProviderUrl(detailUrl, html, text, "TouchGal");
        }
        if ("steambk".equalsIgnoreCase(siteCode))
        {
            return extractSteambkDownloadInfo(detailUrl, html, text);
        }
        if ("vigame".equalsIgnoreCase(siteCode))
        {
            return extractVigameDownloadInfo(detailUrl, html, text);
        }
        if ("ycyshe".equalsIgnoreCase(siteCode))
        {
            return extractYcysheDownloadInfoFast(detailUrl, html, text);
        }
        return extractByProviderUrl(detailUrl, html, text, "Third-party provider");
    }

    private DownloadInfo extractSteambkDownloadInfo(String detailUrl, String html, String text)
    {
        DownloadInfo info = new DownloadInfo();
        String resolvedUrl = extractSteambkDownloadUrlByHttp(detailUrl, html);
        if (!isQuarkShareUrl(resolvedUrl))
        {
            resolvedUrl = extractSteambkDownloadUrlByDirectKeys(detailUrl, html);
        }
        if (!isQuarkShareUrl(resolvedUrl))
        {
            resolvedUrl = extractSteambkDownloadUrlByBrowser(detailUrl, html);
        }
        if (!isQuarkShareUrl(resolvedUrl))
        {
            return info;
        }

        info.url = resolvedUrl;
        info.provider = firstNonBlank(inferProvider(resolvedUrl), "Quark");
        info.extractCode = sanitizeExtractCode(extractNearbyCode(StringUtils.defaultString(text), resolvedUrl));
        return info;
    }

    private String extractSteambkDownloadUrlByDirectKeys(String detailUrl, String html)
    {
        String postId = extractSteambkPostId(detailUrl, html);
        if (StringUtils.isBlank(postId))
        {
            return null;
        }

        String basePath = normalizeUrl(detailUrl,
            "/wp-content/plugins/erphpdown/download.php?postid=" + postId);
        for (int key = 1; key <= 2; key++)
        {
            String candidate = basePath + "&key=" + key + "&index=";
            String resolved = resolveFinalUrlWithCurl(candidate, detailUrl, STEAMBK_CURL_MAX_SECONDS);
            if (isQuarkShareUrl(resolved))
            {
                return resolved;
            }
        }
        return null;
    }

    private String extractSteambkPostId(String detailUrl, String html)
    {
        String downloadUrl = extractFirstLinkMatching(detailUrl, html, "/wp-content/plugins/erphpdown/download.php?postid=");
        String postId = extractQueryParamValue(downloadUrl, "postid");
        if (StringUtils.isNotBlank(postId))
        {
            return postId;
        }

        Matcher jsonMatcher = Pattern.compile("/wp-json/wp/v2/posts/(\\d+)", Pattern.CASE_INSENSITIVE).matcher(StringUtils.defaultString(html));
        if (jsonMatcher.find())
        {
            return jsonMatcher.group(1);
        }

        Matcher pathMatcher = Pattern.compile("/(\\d+)\\.html(?:$|[?#])", Pattern.CASE_INSENSITIVE).matcher(StringUtils.defaultString(detailUrl));
        if (pathMatcher.find())
        {
            return pathMatcher.group(1);
        }
        return null;
    }

    private String extractSteambkDownloadUrlByHttp(String detailUrl, String html)
    {
        String downloadUrl = buildSteambkDownloadPageUrl(detailUrl, html);
        if (StringUtils.isBlank(downloadUrl))
        {
            return null;
        }

        String downloadHtml = fetchHtml(downloadUrl, detailUrl, STEAMBK_CONNECT_TIMEOUT_MS, STEAMBK_READ_TIMEOUT_MS);
        if (StringUtils.isBlank(downloadHtml))
        {
            String resolvedUrl = resolveFinalUrl(downloadUrl, detailUrl, STEAMBK_CONNECT_TIMEOUT_MS, STEAMBK_READ_TIMEOUT_MS);
            return isQuarkShareUrl(resolvedUrl) ? resolvedUrl : null;
        }

        String resolvedUrl = extractFirstQuarkUrl(downloadHtml);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }

        resolvedUrl = extractSteambkQuarkDownloadByKeyLinks(downloadUrl, downloadHtml);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }

        String quarkAnchor = extractAnchorHrefByText(downloadUrl, downloadHtml, "夸克", "夸克网盘", "Quark", "quark");
        if (isQuarkShareUrl(quarkAnchor))
        {
            return quarkAnchor;
        }
        if (StringUtils.isNotBlank(quarkAnchor))
        {
            resolvedUrl = resolveFinalUrl(quarkAnchor, downloadUrl);
            if (isQuarkShareUrl(resolvedUrl))
            {
                return resolvedUrl;
            }
        }

        List<String> qrImages = extractSteambkOtherPanQrImages(downloadUrl, downloadHtml);
        resolvedUrl = decodeQuarkUrlFromQrImages(qrImages, downloadUrl);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }

        resolvedUrl = extractQuarkUrlFromQrServerData(downloadHtml);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }

        resolvedUrl = resolveFinalUrl(downloadUrl, detailUrl, STEAMBK_CONNECT_TIMEOUT_MS, STEAMBK_READ_TIMEOUT_MS);
        return isQuarkShareUrl(resolvedUrl) ? resolvedUrl : null;
    }

    private String buildSteambkDownloadPageUrl(String detailUrl, String html)
    {
        String downloadUrl = extractFirstLinkMatching(detailUrl, html, "/wp-content/plugins/erphpdown/download.php?postid=");
        if (StringUtils.isBlank(downloadUrl))
        {
            downloadUrl = extractFirstLinkMatching(detailUrl, html, "/download?post=");
        }
        if (StringUtils.isNotBlank(downloadUrl))
        {
            return downloadUrl;
        }

        String postId = extractSteambkPostId(detailUrl, html);
        if (StringUtils.isBlank(postId))
        {
            return null;
        }
        return normalizeUrl(detailUrl,
            "/wp-content/plugins/erphpdown/download.php?postid=" + postId + "&index=2");
    }

    private String extractSteambkQuarkDownloadByKeyLinks(String downloadPageUrl, String downloadHtml)
    {
        String bySequentialKeys = extractSteambkQuarkDownloadBySequentialKeys(downloadPageUrl);
        if (isQuarkShareUrl(bySequentialKeys))
        {
            return bySequentialKeys;
        }

        if (StringUtils.isBlank(downloadHtml))
        {
            return null;
        }

        Set<String> candidates = new LinkedHashSet<String>();
        Matcher matcher = Pattern.compile("(?is)href=[\"']([^\"'#]*download\\.php\\?postid=\\d+[^\"'#]*key=\\d+[^\"'#]*)[\"']").matcher(downloadHtml);
        while (matcher.find())
        {
            String href = normalizeUrl(downloadPageUrl, matcher.group(1));
            if (StringUtils.isNotBlank(href))
            {
                candidates.add(href);
            }
        }

        for (String candidate : candidates)
        {
            String resolved = resolveFinalUrl(candidate, downloadPageUrl);
            if (isQuarkShareUrl(resolved))
            {
                return resolved;
            }
        }
        return null;
    }

    private String extractSteambkQuarkDownloadBySequentialKeys(String downloadPageUrl)
    {
        String postId = extractQueryParamValue(downloadPageUrl, "postid");
        if (StringUtils.isBlank(postId))
        {
            return null;
        }

        String basePath = normalizeUrl(downloadPageUrl,
            "/wp-content/plugins/erphpdown/download.php?postid=" + postId);
        for (int key = 1; key <= 2; key++)
        {
            String candidate = basePath + "&key=" + key + "&index=";
            String resolved = resolveFinalUrl(candidate, downloadPageUrl, STEAMBK_CONNECT_TIMEOUT_MS, STEAMBK_READ_TIMEOUT_MS);
            if (!isQuarkShareUrl(resolved))
            {
                resolved = resolveFinalUrlWithCurl(candidate, downloadPageUrl, STEAMBK_CURL_MAX_SECONDS);
            }
            if (isQuarkShareUrl(resolved))
            {
                return resolved;
            }
        }
        return null;
    }

    private String extractQuarkUrlFromQrServerData(String html)
    {
        if (StringUtils.isBlank(html))
        {
            return null;
        }

        Matcher matcher = Pattern.compile("https?://api\\.qrserver\\.com/v1/create-qr-code/\\?[^\"'\\s>]*data=([^\"'\\s>]+)", Pattern.CASE_INSENSITIVE)
            .matcher(html);
        while (matcher.find())
        {
            String decoded = decodeUrlComponent(matcher.group(1));
            if (isQuarkShareUrl(decoded))
            {
                return decoded;
            }
        }
        return null;
    }

    private String decodeUrlComponent(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return null;
        }
        try
        {
            return URLDecoder.decode(value, StandardCharsets.UTF_8.name());
        }
        catch (Exception e)
        {
            return value;
        }
    }

    private String extractQueryParamValue(String url, String name)
    {
        if (StringUtils.isBlank(url) || StringUtils.isBlank(name))
        {
            return null;
        }

        Matcher matcher = Pattern.compile("(?i)(?:\\?|&)" + Pattern.quote(name) + "=([^&#]+)").matcher(url);
        if (matcher.find())
        {
            return matcher.group(1);
        }
        return null;
    }

    private DownloadInfo extractVigameDownloadInfo(String detailUrl, String html, String text)
    {
        DownloadInfo info = new DownloadInfo();
        String payDownloadUrl = extractFirstLinkMatching(detailUrl, html, "/pay-download/");
        String resolvedUrl = extractFirstQuarkUrl(html);
        if (StringUtils.isBlank(resolvedUrl))
        {
            resolvedUrl = extractVigameQrDownloadUrl(html);
        }
        if (StringUtils.isBlank(resolvedUrl) && StringUtils.isNotBlank(payDownloadUrl))
        {
            resolvedUrl = resolveFinalUrl(payDownloadUrl, detailUrl);
        }
        if (StringUtils.isBlank(resolvedUrl) && StringUtils.isNotBlank(payDownloadUrl))
        {
            String downloadHtml = fetchHtml(payDownloadUrl, detailUrl);
            resolvedUrl = extractFirstQuarkUrl(downloadHtml);
        }
        if (StringUtils.isBlank(resolvedUrl))
        {
            return info;
        }

        info.url = resolvedUrl;
        info.provider = firstNonBlank(inferProvider(resolvedUrl), "Quark");
        info.extractCode = extractNearbyCode(text, StringUtils.defaultIfBlank(payDownloadUrl, resolvedUrl));
        return info;
    }

    private DownloadInfo extractYcysheDownloadInfoFast(String detailUrl, String html, String text)
    {
        String downloadPageUrl = extractFirstLinkMatching(detailUrl, html, "/download?post=");
        if (StringUtils.isBlank(downloadPageUrl))
        {
            return new DownloadInfo();
        }

        String downloadHtml = fetchYcysheDownloadPageHtmlByCurl(downloadPageUrl, detailUrl);
        String fastResolvedUrl = extractYcysheResolvedUrlFromDownloadHtml(downloadPageUrl, downloadHtml);
        if (isQuarkShareUrl(fastResolvedUrl))
        {
            return buildYcysheDownloadInfo(text, fastResolvedUrl);
        }
        return extractYcysheDownloadInfo(downloadPageUrl, detailUrl, text, downloadHtml);
    }

    private String extractYcysheDownloadUrlByCurl(String downloadPageUrl, String referer)
    {
        String downloadHtml = fetchYcysheDownloadPageHtmlByCurl(downloadPageUrl, referer);
        if (StringUtils.isBlank(downloadHtml))
        {
            return null;
        }

        String resolvedUrl = extractYcysheResolvedUrlFromDownloadHtml(downloadPageUrl, downloadHtml);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }
        return null;
    }

    private DownloadInfo extractYcysheDownloadInfo(String detailUrl, String html, String text)
    {
        DownloadInfo info = new DownloadInfo();
        String downloadPageUrl = extractFirstLinkMatching(detailUrl, html, "/download?post=");
        if (StringUtils.isBlank(downloadPageUrl))
        {
            return info;
        }

        String downloadHtml = fetchHtml(downloadPageUrl, detailUrl);
        String payDownloadUrl = extractAnchorHrefByText(downloadPageUrl, downloadHtml, "夸克", "夸克网盘", "Quark");
        String resolvedUrl = null;
        if (StringUtils.isNotBlank(payDownloadUrl))
        {
            resolvedUrl = resolveFinalUrl(payDownloadUrl, downloadPageUrl);
        }
        if (!isQuarkShareUrl(resolvedUrl))
        {
            resolvedUrl = extractFirstQuarkUrl(downloadHtml);
        }
        if (!isQuarkShareUrl(resolvedUrl))
        {
            resolvedUrl = extractQuarkUrlFromQrServerData(downloadHtml);
        }
        if (!isQuarkShareUrl(resolvedUrl))
        {
            RenderedSnapshot snapshot = captureRenderedPage(downloadPageUrl, null, 1200L);
            String renderedAnchor = snapshot != null ? extractAnchorHrefByText(downloadPageUrl, snapshot.getHtml(), "夸克", "夸克网盘", "Quark") : null;
            if (StringUtils.isNotBlank(renderedAnchor))
            {
                resolvedUrl = resolveFinalUrl(renderedAnchor, downloadPageUrl);
            }
            if (!isQuarkShareUrl(resolvedUrl))
            {
                resolvedUrl = extractFirstQuarkUrl(snapshot);
            }
            if (!isQuarkShareUrl(resolvedUrl))
            {
                resolvedUrl = extractYcysheDownloadUrlByBrowser(downloadPageUrl);
            }
        }
        if (!isQuarkShareUrl(resolvedUrl))
        {
            return info;
        }

        info.url = resolvedUrl;
        info.provider = firstNonBlank(inferProvider(resolvedUrl), "Quark");
        info.extractCode = sanitizeExtractCode(extractLabeledPassword(text));
        return info;
    }

    private DownloadInfo extractYcysheDownloadInfo(String downloadPageUrl, String detailUrl, String text, String preloadedDownloadHtml)
    {
        DownloadInfo info = new DownloadInfo();
        if (StringUtils.isBlank(downloadPageUrl))
        {
            return info;
        }

        String downloadHtml = chooseRicherHtml(preloadedDownloadHtml, fetchHtml(downloadPageUrl, detailUrl));
        String resolvedUrl = extractYcysheResolvedUrlFromDownloadHtml(downloadPageUrl, downloadHtml);
        if (!isQuarkShareUrl(resolvedUrl))
        {
            resolvedUrl = extractYcysheDownloadUrlByBrowser(downloadPageUrl);
        }
        if (!isQuarkShareUrl(resolvedUrl))
        {
            return info;
        }
        return buildYcysheDownloadInfo(text, resolvedUrl);
    }

    private DownloadInfo buildYcysheDownloadInfo(String text, String resolvedUrl)
    {
        DownloadInfo info = new DownloadInfo();
        if (!isQuarkShareUrl(resolvedUrl))
        {
            return info;
        }
        info.url = resolvedUrl;
        info.provider = firstNonBlank(inferProvider(resolvedUrl), "Quark");
        info.extractCode = sanitizeExtractCode(extractLabeledPassword(text));
        return info;
    }

    private String extractYcysheDownloadUrlByBrowser(String downloadPageUrl)
    {
        RenderedSnapshot snapshot = captureRenderedPage(downloadPageUrl, buildYcysheOpenQuarkScript(), 2200L);
        String resolvedUrl = extractFirstQuarkUrl(snapshot);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }
        if (snapshot != null && isQuarkShareUrl(snapshot.getUrl()))
        {
            return snapshot.getUrl();
        }
        return null;
    }

    private String fetchYcysheDownloadPageHtmlByCurl(String downloadPageUrl, String referer)
    {
        Path cookieJar = null;
        try
        {
            cookieJar = Files.createTempFile("gk-ycyshe-", ".cookies");
            String firstHtml = fetchHtmlWithCurl(downloadPageUrl, referer, cookieJar, YCYSHE_CURL_MAX_SECONDS);
            String secondHtml = fetchHtmlWithCurl(downloadPageUrl, referer, cookieJar, YCYSHE_CURL_MAX_SECONDS);
            return chooseRicherHtml(firstHtml, secondHtml);
        }
        catch (Exception e)
        {
            return null;
        }
        finally
        {
            deleteIfExistsQuietly(cookieJar);
        }
    }

    private String extractYcysheResolvedUrlFromDownloadHtml(String downloadPageUrl, String downloadHtml)
    {
        String resolvedUrl = extractFirstQuarkUrl(downloadHtml);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }

        resolvedUrl = extractQuarkUrlFromQrServerData(downloadHtml);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }

        String payDownloadUrl = extractAnchorHrefByText(downloadPageUrl, downloadHtml, "Quark", "quark");
        if (StringUtils.isBlank(payDownloadUrl))
        {
            payDownloadUrl = extractFirstLinkMatching(downloadPageUrl, downloadHtml, "/pay-download/");
        }
        if (StringUtils.isBlank(payDownloadUrl))
        {
            return null;
        }

        resolvedUrl = resolveFinalUrl(payDownloadUrl, downloadPageUrl, YCYSHE_CONNECT_TIMEOUT_MS, YCYSHE_READ_TIMEOUT_MS);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }

        resolvedUrl = resolveFinalUrlWithCurl(payDownloadUrl, downloadPageUrl, YCYSHE_CURL_MAX_SECONDS);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }

        String payDownloadHtml = fetchHtmlWithCurl(payDownloadUrl, downloadPageUrl, null, YCYSHE_CURL_MAX_SECONDS);
        resolvedUrl = extractFirstQuarkUrl(payDownloadHtml);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }
        resolvedUrl = extractQuarkUrlFromQrServerData(payDownloadHtml);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }
        return null;
    }

    private String chooseRicherHtml(String firstHtml, String secondHtml)
    {
        String first = StringUtils.trimToNull(firstHtml);
        String second = StringUtils.trimToNull(secondHtml);
        if (first == null)
        {
            return second;
        }
        if (second == null)
        {
            return first;
        }
        return second.length() >= first.length() ? second : first;
    }

    private String extractSteambkDownloadUrlByBrowser(String detailUrl, String html)
    {
        String downloadPageUrl = buildSteambkDownloadPageUrl(detailUrl, html);
        String targetUrl = StringUtils.defaultIfBlank(downloadPageUrl, detailUrl);
        RenderedSnapshot snapshot = captureRenderedPage(targetUrl, buildSteambkQuarkScript(), 1600L);
        if (snapshot == null || isSteambkLoginRequired(snapshot))
        {
            return null;
        }

        String resolvedUrl = extractFirstQuarkUrl(snapshot);
        if (isQuarkShareUrl(resolvedUrl))
        {
            return resolvedUrl;
        }

        String quarkAnchor = extractAnchorHrefByText(detailUrl, snapshot.getHtml(), "夸克", "夸克网盘", "Quark", "quark");
        if (isQuarkShareUrl(quarkAnchor))
        {
            return quarkAnchor;
        }
        if (StringUtils.isNotBlank(quarkAnchor))
        {
            String browserResolved = resolveFinalUrl(quarkAnchor, targetUrl, STEAMBK_CONNECT_TIMEOUT_MS, STEAMBK_READ_TIMEOUT_MS);
            if (isQuarkShareUrl(browserResolved))
            {
                return browserResolved;
            }
        }
        String fromQr = decodeQuarkUrlFromQrImages(extractSteambkOtherPanQrImages(targetUrl, snapshot.getHtml()), targetUrl);
        if (isQuarkShareUrl(fromQr))
        {
            return fromQr;
        }
        return null;
    }

    private String buildYcysheOpenQuarkScript()
    {
        return "(() => {"
            + "const link = [...document.querySelectorAll('a')]"
            + ".find(a => /夸克|Quark/i.test((a.textContent || '') + ' ' + (a.href || '')));"
            + "if (link) { link.target = '_self'; link.click(); }"
            + "})()";
    }

    private String buildSteambkOpenOtherPanScript()
    {
        return "(() => {"
            + "const ack = [...document.querySelectorAll('.gh-dialog-btn, .gh-dialog button')]"
            + ".find(el => /已阅/.test(el.textContent || ''));"
            + "if (ack) { ack.click(); }"
            + "const buttons = document.querySelectorAll('.erphpdown-cart .down');"
            + "if (buttons.length > 1) { buttons[1].click(); }"
            + "})()";
    }

    private String buildSteambkQuarkScript()
    {
        return "(() => new Promise(resolve => {"
            + "const clickFirst = (selector, pattern) => {"
            + "const nodes = Array.from(document.querySelectorAll(selector));"
            + "const target = nodes.find(el => pattern.test(((el.textContent || '') + ' ' + (el.getAttribute('title') || '') + ' ' + (el.getAttribute('aria-label') || '')).trim()));"
            + "if (!target) { return false; }"
            + "if (target.tagName === 'A') { target.target = '_self'; }"
            + "target.click();"
            + "return true;"
            + "};"
            + "const closeHints = () => clickFirst('.gh-dialog-btn, .gh-dialog button, .modal button, .modal .btn', /read|agree|ok|know|close|confirm|continue|我已阅读|已阅读|知道了|关闭|确定|继续|同意/i);"
            + "const clickDownload = () => clickFirst('a,button,.down,.erphpdown-down a,.erphpdown-cart .down', /quark|夸克|other|other\\s*drive|other\\s*netdisk|其他网盘|立即下载|下载|download/i);"
            + "closeHints();"
            + "clickDownload();"
            + "setTimeout(() => { closeHints(); clickDownload(); }, 500);"
            + "setTimeout(() => { closeHints(); clickDownload(); }, 1100);"
            + "setTimeout(() => resolve(true), 1600);"
            + "}))()";
    }

    private boolean isSteambkLoginRequired(RenderedSnapshot snapshot)
    {
        if (snapshot == null)
        {
            return false;
        }
        String html = StringUtils.defaultString(snapshot.getHtml());
        String url = StringUtils.defaultString(snapshot.getUrl());
        return html.contains("sign-show")
            || html.contains("id=\"sign-in\"")
            || html.contains("忘记密码")
            || url.contains("/login");
    }

    private boolean isQuarkShareUrl(String url)
    {
        return StringUtils.isNotBlank(url)
            && url.toLowerCase().startsWith("https://pan.quark.cn/s/");
    }

    private String extractAnchorHrefByText(String detailUrl, String html, String... keywords)
    {
        if (StringUtils.isBlank(html) || keywords == null || keywords.length == 0)
        {
            return null;
        }
        Matcher matcher = LINK_PATTERN.matcher(html);
        while (matcher.find())
        {
            String linkText = stripHtml(matcher.group(2));
            for (String keyword : keywords)
            {
                if (StringUtils.isBlank(keyword))
                {
                    continue;
                }
                if (StringUtils.containsIgnoreCase(linkText, keyword))
                {
                    return normalizeUrl(detailUrl, matcher.group(1));
                }
            }
        }
        return null;
    }

    private List<String> extractSteambkOtherPanQrImages(String detailUrl, String html)
    {
        Set<String> urls = new LinkedHashSet<String>();
        if (StringUtils.isBlank(html))
        {
            return new ArrayList<String>();
        }
        Matcher blockMatcher = Pattern.compile("(?is)<div class=\"erphpdown-child clearfix\">.*?其它网盘.*?</div>").matcher(html);
        while (blockMatcher.find())
        {
            Matcher imageMatcher = Pattern.compile("(?is)<img[^>]+src=[\"']([^\"']+)[\"']").matcher(blockMatcher.group());
            while (imageMatcher.find())
            {
                String normalized = normalizeUrl(detailUrl, imageMatcher.group(1));
                if (StringUtils.isBlank(normalized))
                {
                    continue;
                }
                urls.add(normalized);
            }
        }
        return new ArrayList<String>(urls);
    }

    private String decodeQuarkUrlFromQrImages(List<String> imageUrls, String referer)
    {
        if (imageUrls == null || imageUrls.isEmpty())
        {
            return null;
        }
        for (String imageUrl : imageUrls)
        {
            String decoded = decodeQrContentFromImage(imageUrl, referer);
            if (StringUtils.containsIgnoreCase(decoded, "pan.quark.cn"))
            {
                return extractFirstQuarkUrl(decoded);
            }
        }
        return null;
    }

    private String extractFirstLinkMatching(String detailUrl, String html, String keyword)
    {
        Matcher matcher = LINK_PATTERN.matcher(html);
        while (matcher.find())
        {
            String href = normalizeUrl(detailUrl, matcher.group(1));
            if (StringUtils.containsIgnoreCase(StringUtils.defaultString(href), keyword))
            {
                return href;
            }
        }
        return null;
    }

    private DownloadInfo extractByProviderUrl(String detailUrl, String html, String text, String defaultProvider)
    {
        DownloadInfo info = new DownloadInfo();
        Matcher matcher = LINK_PATTERN.matcher(html);
        while (matcher.find())
        {
            String anchorText = stripHtml(matcher.group(2));
            String href = resolveDownloadUrl(detailUrl, matcher.group(1), anchorText);
            if (!isDownloadCandidate(href, anchorText))
            {
                continue;
            }
            info.url = href;
            info.provider = firstNonBlank(inferProvider(anchorText), inferProvider(href), defaultProvider, "Third-party provider");
            info.extractCode = firstNonBlank(info.extractCode, extractNearbyCode(text, href));
            return info;
        }

        Matcher urlMatcher = URL_PATTERN.matcher(html);
        while (urlMatcher.find())
        {
            String candidate = normalizeUrl(detailUrl, urlMatcher.group(1));
            if (!isDownloadCandidate(candidate, candidate))
            {
                continue;
            }
            info.url = candidate;
            info.provider = firstNonBlank(inferProvider(candidate), defaultProvider, "Third-party provider");
            info.extractCode = firstNonBlank(info.extractCode, extractNearbyCode(text, candidate));
            return info;
        }

        Matcher extractMatcher = EXTRACT_PATTERN.matcher(text);
        if (extractMatcher.find())
        {
            info.extractCode = sanitizeExtractCode(extractMatcher.group(1));
        }
        return info;
    }

    private String extractLabeledPassword(String text)
    {
        String labeled = extractLabeledValue(text, "???", "???", "????", "??????", "??");
        return sanitizeExtractCode(labeled);
    }

    private String extractNearbyCode(String text, String url)
    {
        if (StringUtils.isBlank(text) || StringUtils.isBlank(url))
        {
            return null;
        }
        int index = text.indexOf(url);
        if (index < 0)
        {
            return null;
        }
        int end = Math.min(text.length(), index + url.length() + 160);
        Matcher matcher = EXTRACT_PATTERN.matcher(text.substring(index, end));
        if (matcher.find())
        {
            return sanitizeExtractCode(matcher.group(1));
        }
        return null;
    }

    private String sanitizeExtractCode(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() < 3 || normalized.length() > 8)
        {
            return null;
        }
        String lower = normalized.toLowerCase();
        if ("http".equals(lower) || "https".equals(lower) || lower.startsWith("http"))
        {
            return null;
        }
        return normalized;
    }

    private boolean looksLikeNoiseVersion(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return false;
        }
        String normalized = value.trim().toLowerCase();
        return normalized.matches("\\d(?:\\.\\d)?")
            || normalized.contains("winlator")
            || normalized.contains("quark")
            || normalized.contains("??")
            || normalized.contains("??")
            || normalized.contains("???");
    }

    private boolean looksLikeNoiseSize(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return false;
        }
        String normalized = value.trim().toUpperCase();
        return normalized.endsWith("K")
            || normalized.endsWith("KB")
            || normalized.endsWith("TB")
            || normalized.matches("\\d+(?:\\.\\d+)?");
    }

    private boolean isDownloadCandidate(String href, String anchorText)
    {
        if (StringUtils.isBlank(href))
        {
            return false;
        }
        String source = (StringUtils.defaultString(href) + " " + StringUtils.defaultString(anchorText)).toLowerCase();
        if (source.contains("download.php?postid="))
        {
            return false;
        }
        return source.contains("pan.baidu")
            || source.contains("pan.touchgal.net")
            || source.contains("touchgal.net/s/")
            || source.contains("touchgal.ink/redirect?url=")
            || source.contains("pan.quark")
            || source.contains("quark.cn")
            || source.contains("123684")
            || source.contains("123865")
            || source.contains("123pan")
            || source.contains("lanzou")
            || source.contains("aliyundrive")
            || source.contains("alipan")
            || source.contains("uc.cn")
            || source.contains("??")
            || source.contains("??")
            || source.contains("??")
            || source.contains("??")
            || source.contains("uc??");
    }

    private String inferProvider(String source)
    {
        if (StringUtils.isBlank(source))
        {
            return null;
        }
        String value = source.toLowerCase();
        if (value.contains("pan.touchgal.net") || value.contains("touchgal 资源盘"))
        {
            return "TouchGal Resource Disk";
        }
        if (value.contains("quark") || value.contains("夸克"))
        {
            return "Quark";
        }
        if (value.contains("pan.baidu") || value.contains("百度"))
        {
            return "Baidu Netdisk";
        }
        if (value.contains("123pan") || value.contains("123684") || value.contains("123865"))
        {
            return "123Pan";
        }
        if (value.contains("lanzou") || value.contains("蓝奏"))
        {
            return "Lanzou";
        }
        if (value.contains("aliyundrive") || value.contains("alipan") || value.contains("阿里"))
        {
            return "Aliyun Drive";
        }
        if (value.contains("uc.cn") || value.contains("uc网盘"))
        {
            return "UC Drive";
        }
        if (value.contains("迅雷"))
        {
            return "Thunder";
        }
        return null;
    }

    private String extractVigameQrDownloadUrl(String html)
    {
        Matcher matcher = VIGAME_QUARK_IMAGE_PATTERN.matcher(StringUtils.defaultString(html));
        if (!matcher.find())
        {
            return null;
        }
        return "https://pan.quark.cn/s/" + matcher.group(1);
    }

    private String buildTouchgalOpenResourceScript()
    {
        return "(() => new Promise(resolve => { "
            + "const deadline = Date.now() + 12000; "
            + "const tick = () => { "
            + "const tab = Array.from(document.querySelectorAll('[role=\\\"tab\\\"]'))"
            + ".find(item => item.textContent && item.textContent.indexOf('????') >= 0); "
            + "if (tab && tab.getAttribute('aria-selected') !== 'true') { tab.click(); } "
            + "const cards = Array.from(document.querySelectorAll('[id^=\\\"resource-\\\"]')); "
            + "const official = cards.find(item => item.innerText && item.innerText.indexOf('TouchGal ?? (????)') >= 0); "
            + "if (official) { "
            + "const button = official.querySelector('button[aria-label=\\\"?? Galgame ??\\\"]'); "
            + "if (button) { button.click(); setTimeout(() => resolve(true), 1800); return; } "
            + "} "
            + "if (Date.now() > deadline) { resolve(false); return; } "
            + "setTimeout(tick, 300); "
            + "}; "
            + "tick(); "
            + "}))()";
    }

    private String buildTouchgalCollectResourceScript()
    {
        return "(() => new Promise(resolve => { "
            + "const deadline = Date.now() + 12000; "
            + "const tick = () => { "
            + "const tab = Array.from(document.querySelectorAll('[role=\\\"tab\\\"]'))"
            + ".find(item => item.textContent && item.textContent.indexOf('????') >= 0); "
            + "if (tab && tab.getAttribute('aria-selected') !== 'true') { tab.click(); } "
            + "const cards = Array.from(document.querySelectorAll('[id^=\\\"resource-\\\"]')); "
            + "const official = cards.find(item => item.innerText && item.innerText.indexOf('TouchGal ?? (????)') >= 0); "
            + "if (!official) { "
            + "if (Date.now() > deadline) { resolve(JSON.stringify({})); return; } "
            + "setTimeout(tick, 300); return; "
            + "} "
            + "const button = official.querySelector('button[aria-label=\\\"?? Galgame ??\\\"]'); "
            + "if (button) { button.click(); } "
            + "setTimeout(() => { "
            + "const link = official.querySelector('a[href*=\\\"pan.touchgal.net\\\"], a[href*=\\\"redirect?url=\\\"]'); "
            + "const sizeNode = Array.from(official.querySelectorAll('*')).find(item => item.textContent && /\\d+(?:\\.\\d+)?\\s*(?:TB|GB|MB|KB)/.test(item.textContent)); "
            + "const sizeMatch = sizeNode ? sizeNode.textContent.match(/\\d+(?:\\.\\d+)?\\s*(?:TB|GB|MB|KB)/) : null; "
            + "resolve(JSON.stringify({ downloadUrl: link ? (link.textContent || link.href) : null, fileSize: sizeMatch ? sizeMatch[0] : null })); "
            + "}, 1800); "
            + "}; "
            + "tick(); "
            + "}))()";
    }

    private RenderedSnapshot captureRenderedPage(String targetUrl, String actionScript, long waitMillis)
    {
    
        if (StringUtils.isBlank(targetUrl))
        {
            return null;
        }
        String session = "gk-render-" + System.currentTimeMillis();
        try
        {
            primeBrowserSessionCookies(session, targetUrl);
            runPlaywrightCommand(session, "open", targetUrl);
            if (StringUtils.isNotBlank(actionScript))
            {
                runPlaywrightCommand(session, "eval", actionScript);
            }
            if (waitMillis > 0)
            {
                Thread.sleep(waitMillis);
            }
            String output = runPlaywrightCommand(
                session,
                "eval",
                buildRenderedSnapshotScript(Math.max(6000L, waitMillis)),
                "--raw");
            String json = normalizeCliJson(output);
            if (StringUtils.isBlank(json))
            {
                throw new ServiceException("browser empty response");
            }
            JSONObject object = JSON.parseObject(json);
            RenderedSnapshot snapshot = new RenderedSnapshot();
            snapshot.setUrl(object.getString("url"));
            snapshot.setHtml(object.getString("html"));
            return snapshot;
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("browser render failed: "
                + StringUtils.left(StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName()), 160));
        }
    }

    private String extractFirstQuarkUrl(RenderedSnapshot snapshot)
    {
        if (snapshot == null)
        {
            return null;
        }
        return extractFirstQuarkUrl(StringUtils.defaultString(snapshot.getUrl()) + "\n" + StringUtils.defaultString(snapshot.getHtml()));
    }

    private String extractFirstQuarkUrl(String text)
    {
        if (StringUtils.isBlank(text))
        {
            return null;
        }

        Matcher directMatcher = Pattern.compile("https?://(?:pan\\.)?quark\\.cn/s/[A-Za-z0-9]+", Pattern.CASE_INSENSITIVE).matcher(text);
        if (directMatcher.find())
        {
            return directMatcher.group();
        }

        Matcher encodedMatcher = Pattern.compile("https%3A%2F%2F(?:pan%2E)?quark%2Ecn%2Fs%2F[0-9A-Za-z]+", Pattern.CASE_INSENSITIVE).matcher(text);
        if (encodedMatcher.find())
        {
            try
            {
                return URLDecoder.decode(encodedMatcher.group(), "UTF-8");
            }
            catch (Exception e)
            {
                return null;
            }
        }

        Matcher qrMatcher = VIGAME_QUARK_IMAGE_PATTERN.matcher(text);
        if (qrMatcher.find())
        {
            return "https://pan.quark.cn/s/" + qrMatcher.group(1);
        }
        return null;
    }

    private String resolveFinalUrl(String targetUrl, String referer)
    {
        return resolveFinalUrl(targetUrl, referer, 15000, 15000);
    }

    private String buildRenderedSnapshotScript(long waitMillis)
    {
        return "JSON.stringify({url:location.href,html:document.documentElement.outerHTML,title:document.title||'',text:document.body?document.body.innerText.slice(0,160):''})";
    }

    private String resolveFinalUrl(String targetUrl, String referer, int connectTimeoutMillis, int readTimeoutMillis)
    {
        if (StringUtils.isBlank(targetUrl))
        {
            return null;
        }
        try
        {
            HttpURLConnection connection = openConnection(
                targetUrl,
                "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8",
                referer,
                connectTimeoutMillis,
                readTimeoutMillis);
            connection.connect();
            try (InputStream ignored = connection.getInputStream())
            {
                return connection.getURL().toString();
            }
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private String resolveFinalUrlWithCurl(String targetUrl, String referer)
    {
        return resolveFinalUrlWithCurl(targetUrl, referer, 45);
    }

    private String resolveFinalUrlWithCurl(String targetUrl, String referer, int maxSeconds)
    {
        if (StringUtils.isBlank(targetUrl))
        {
            return null;
        }
        try
        {
            List<String> command = new ArrayList<String>();
            command.add(isWindows() ? "curl.exe" : "curl");
            command.add("-L");
            command.add("-s");
            command.add("--connect-timeout");
            command.add(String.valueOf(Math.max(2, Math.min(6, maxSeconds))));
            command.add("--max-time");
            command.add(String.valueOf(Math.max(4, maxSeconds)));
            command.add("-o");
            command.add(isWindows() ? "NUL" : "/dev/null");
            command.add("-w");
            command.add("%{url_effective}");
            command.add("-A");
            command.add("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36");
            if (StringUtils.isNotBlank(referer))
            {
                command.add("-H");
                command.add("Referer: " + referer);
            }
            String cookieHeader = getCookieHeaderForUrl(targetUrl);
            if (StringUtils.isNotBlank(cookieHeader))
            {
                command.add("-H");
                command.add("Cookie: " + cookieHeader);
            }
            command.add(targetUrl);

            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.directory(new java.io.File(System.getProperty("user.dir")));
            Process process = processBuilder.start();
            if (useAsyncProcessRead())
            {
                CompletableFuture<String> stdoutFuture = CompletableFuture.supplyAsync(() -> readStreamQuietly(process.getInputStream()));
                CompletableFuture<String> stderrFuture = CompletableFuture.supplyAsync(() -> readStreamQuietly(process.getErrorStream()));
                boolean finished = process.waitFor(Math.max(8, maxSeconds + 2), TimeUnit.SECONDS);
                if (!finished)
                {
                    process.destroyForcibly();
                    return null;
                }
                String stdout = stdoutFuture.get(3, TimeUnit.SECONDS);
                String stderr = stderrFuture.get(3, TimeUnit.SECONDS);
                if (process.exitValue() != 0)
                {
                    return null;
                }
                String resolved = StringUtils.trimToNull(stdout);
                if (StringUtils.isBlank(resolved))
                {
                    resolved = StringUtils.trimToNull(stderr);
                }
                return resolved;
            }
            String stdout = readStream(process.getInputStream());
            String stderr = readStream(process.getErrorStream());
            boolean finished = process.waitFor(Math.max(8, maxSeconds + 2), TimeUnit.SECONDS);
            if (!finished)
            {
                process.destroyForcibly();
                return null;
            }
            if (process.exitValue() != 0)
            {
                return null;
            }
            String resolved = StringUtils.trimToNull(stdout);
            if (StringUtils.isBlank(resolved))
            {
                resolved = StringUtils.trimToNull(stderr);
            }
            return resolved;
        }
        catch (Exception e)
        {
            throw new ServiceException("浏览器渲染采集失败: " + StringUtils.left(StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName()), 160));
        }
    }

    private String fetchHtmlWithCurl(String targetUrl, String referer, Path cookieJar, int maxSeconds)
    {
        if (StringUtils.isBlank(targetUrl))
        {
            return null;
        }
        try
        {
            List<String> command = new ArrayList<String>();
            command.add(isWindows() ? "curl.exe" : "curl");
            command.add("-L");
            command.add("-s");
            command.add("--compressed");
            command.add("--connect-timeout");
            command.add(String.valueOf(Math.max(2, Math.min(6, maxSeconds))));
            command.add("--max-time");
            command.add(String.valueOf(Math.max(4, maxSeconds)));
            command.add("-A");
            command.add("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36");
            command.add("-H");
            command.add("Accept: text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            command.add("-H");
            command.add("Accept-Language: zh-CN,zh;q=0.9,en;q=0.8");
            command.add("-H");
            command.add("Cache-Control: no-cache");
            if (StringUtils.isNotBlank(referer))
            {
                command.add("-H");
                command.add("Referer: " + referer);
            }
            if (cookieJar != null)
            {
                command.add("-c");
                command.add(cookieJar.toString());
                if (Files.exists(cookieJar))
                {
                    command.add("-b");
                    command.add(cookieJar.toString());
                }
            }
            String cookieHeader = getCookieHeaderForUrl(targetUrl);
            if (StringUtils.isNotBlank(cookieHeader))
            {
                command.add("-H");
                command.add("Cookie: " + cookieHeader);
            }
            command.add(targetUrl);

            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.directory(new java.io.File(System.getProperty("user.dir")));
            Process process = processBuilder.start();
            if (useAsyncProcessRead())
            {
                CompletableFuture<String> stdoutFuture = CompletableFuture.supplyAsync(() -> readStreamQuietly(process.getInputStream()));
                CompletableFuture<String> stderrFuture = CompletableFuture.supplyAsync(() -> readStreamQuietly(process.getErrorStream()));
                boolean finished = process.waitFor(Math.max(8, maxSeconds + 2), TimeUnit.SECONDS);
                if (!finished)
                {
                    process.destroyForcibly();
                    return null;
                }
                String stdout = stdoutFuture.get(3, TimeUnit.SECONDS);
                stderrFuture.get(3, TimeUnit.SECONDS);
                if (process.exitValue() != 0)
                {
                    return null;
                }
                return StringUtils.trimToNull(stdout);
            }
            String stdout = readStream(process.getInputStream());
            readStream(process.getErrorStream());
            boolean finished = process.waitFor(Math.max(8, maxSeconds + 2), TimeUnit.SECONDS);
            if (!finished)
            {
                process.destroyForcibly();
                return null;
            }
            if (process.exitValue() != 0)
            {
                return null;
            }
            return StringUtils.trimToNull(stdout);
        }
        catch (Exception e)
        {
            throw new ServiceException("浏览器渲染采集失败: " + StringUtils.left(StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName()), 180));
        }
    }

    private byte[] fetchBinary(String targetUrl, String referer)
    {
        if (StringUtils.isBlank(targetUrl))
        {
            return null;
        }
        try
        {
            HttpURLConnection connection = openConnection(
                targetUrl,
                "image/avif,image/webp,image/apng,image/*,*/*;q=0.8",
                referer);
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
        catch (Exception e)
        {
            throw new ServiceException("浏览器渲染采集失败: "
                + StringUtils.left(StringUtils.defaultIfBlank(e.getMessage(), e.getClass().getSimpleName()), 180));
        }
    }

    private String decodeQrContentFromImage(String imageUrl, String referer)
    {
        byte[] bytes = fetchBinary(imageUrl, referer);
        if (bytes == null || bytes.length == 0)
        {
            return null;
        }
        try
        {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null)
            {
                return null;
            }
            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
            Result result = new MultiFormatReader().decode(bitmap);
            return result != null ? StringUtils.trimToNull(result.getText()) : null;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private String resolveBrowserDownloadUrl(String detailUrl, String targetUrl)
    {
        try
        {
            String session = "gk-download-" + System.currentTimeMillis();
            primeBrowserSessionCookies(session, targetUrl);
            runPlaywrightCommand(session, "open", targetUrl);
            String output = runPlaywrightCommand(
                session,
                "eval",
                "(() => new Promise(resolve => { setTimeout(() => resolve(JSON.stringify({ url: window.location.href })), 3500); }))()",
                "--raw");
            runPlaywrightCommand(session, "close");

            String json = normalizeCliJson(output);
            if (StringUtils.isBlank(json))
            {
                return null;
            }
            JSONObject object = JSON.parseObject(json);
            return StringUtils.trimToNull(object.getString("url"));
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private HttpURLConnection openConnection(String targetUrl, String accept, String referer) throws Exception
    {
        return openConnection(targetUrl, accept, referer, 15000, 15000);
    }

    private HttpURLConnection openConnection(String targetUrl, String accept, String referer, int connectTimeoutMillis, int readTimeoutMillis) throws Exception
    {
        HttpURLConnection connection = (HttpURLConnection) new URL(targetUrl).openConnection();
        connection.setConnectTimeout(connectTimeoutMillis);
        connection.setReadTimeout(readTimeoutMillis);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36");
        connection.setRequestProperty("Accept", StringUtils.defaultIfBlank(accept, "*/*"));
        connection.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
        connection.setRequestProperty("Cache-Control", "no-cache");
        if (StringUtils.isNotBlank(referer))
        {
            connection.setRequestProperty("Referer", referer);
        }
        String cookieHeader = getCookieHeaderForUrl(targetUrl);
        if (StringUtils.isNotBlank(cookieHeader))
        {
            connection.setRequestProperty("Cookie", cookieHeader);
        }
        return connection;
    }

    private void primeBrowserSessionCookies(String session, String targetUrl)
    {
        String cookieHeader = getCookieHeaderForUrl(targetUrl);
        if (StringUtils.isBlank(cookieHeader))
        {
            return;
        }
        try
        {
            URL url = new URL(targetUrl);
            String origin = url.getProtocol() + "://" + url.getHost();
            runPlaywrightCommand(session, "open", origin);
            runPlaywrightCommand(session, "eval", buildCookieInjectionScript(url.getHost(), cookieHeader));
            Thread.sleep(600L);
        }
        catch (Exception e)
        {
            return;
        }
    }

    private String buildCookieInjectionScript(String host, String cookieHeader)
    {
        StringBuilder builder = new StringBuilder();
        builder.append("(() => {");
        for (String pair : cookieHeader.split(";"))
        {
            String value = StringUtils.trimToEmpty(pair);
            int index = value.indexOf('=');
            if (index <= 0)
            {
                continue;
            }
            String name = value.substring(0, index).trim();
            String cookieValue = value.substring(index + 1).trim();
            if (StringUtils.isBlank(name) || StringUtils.isBlank(cookieValue))
            {
                continue;
            }
            builder.append("document.cookie='")
                .append(escapeJsCookie(name))
                .append("=")
                .append(escapeJsCookie(cookieValue))
                .append("; path=/; domain=.")
                .append(escapeJsCookie(host.replaceFirst("^www\\.", "")))
                .append("';");
        }
        builder.append("})()");
        return builder.toString();
    }

    private String escapeJsCookie(String value)
    {
        return StringUtils.defaultString(value)
            .replace("\\", "\\\\")
            .replace("'", "\\'");
    }

    private String getCookieHeaderForUrl(String targetUrl)
    {
        if (StringUtils.isBlank(targetUrl))
        {
            return null;
        }
        try
        {
            String host = new URL(targetUrl).getHost().toLowerCase();
            if (host.contains("steambk.com"))
            {
                return firstNonBlank(
                    System.getenv("GK_STEAMBK_COOKIE"),
                    readCookieFile("steambk.cookie.txt"),
                    readCookieFile("www.steambk.com.cookie.txt"));
            }
        }
        catch (Exception e)
        {
            return null;
        }
        return null;
    }

    private String readCookieFile(String fileName)
    {
        try
        {
            Path cookieFile = Paths.get(System.getProperty("user.dir"), COOKIE_DIR_NAME, fileName);
            if (!Files.exists(cookieFile))
            {
                return null;
            }
            return StringUtils.trimToNull(new String(Files.readAllBytes(cookieFile), StandardCharsets.UTF_8));
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private void deleteIfExistsQuietly(Path path)
    {
        if (path == null)
        {
            return;
        }
        try
        {
            Files.deleteIfExists(path);
        }
        catch (Exception e)
        {
            return;
        }
    }

    private String resolveDownloadUrl(String detailUrl, String href, String anchorText)
    {
        String normalized = normalizeUrl(detailUrl, href);
        if (StringUtils.isBlank(normalized))
        {
            return null;
        }

        if (normalized.contains("/redirect?url="))
        {
            String redirected = decodeRedirectTarget(normalized);
            if (StringUtils.isNotBlank(redirected))
            {
                return redirected;
            }
        }

        if (StringUtils.isNotBlank(anchorText))
        {
            Matcher matcher = URL_PATTERN.matcher(anchorText);
            if (matcher.find())
            {
                return matcher.group(1);
            }
        }
        return normalized;
    }

    private String decodeRedirectTarget(String url)
    {
        int index = url.indexOf("url=");
        if (index < 0)
        {
            return null;
        }
        String encoded = url.substring(index + 4);
        int ampIndex = encoded.indexOf('&');
        if (ampIndex >= 0)
        {
            encoded = encoded.substring(0, ampIndex);
        }
        try
        {
            return URLDecoder.decode(encoded, "UTF-8");
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private boolean isWindows()
    {
        return System.getProperty("os.name").toLowerCase().contains("win");
    }

    private static class DownloadInfo
    {
        private String url;
        private String extractCode;
        private String provider;
    }

    private static class RenderedSnapshot
    {
        private String html;
        private String url;

        public String getHtml()
        {
            return html;
        }

        public void setHtml(String html)
        {
            this.html = html;
        }

        public String getUrl()
        {
            return url;
        }

        public void setUrl(String url)
        {
            this.url = url;
        }
    }
}




