package com.ruoyi.system.service.impl;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ruoyi.system.domain.GkOnlineDownloadEntry;
import com.ruoyi.system.domain.GkOnlineDownloadResult;
import com.ruoyi.system.domain.SysConfig;
import com.ruoyi.system.service.IGkOnlineDownloadService;
import com.ruoyi.system.service.ISysConfigService;

@Service
public class GkOnlineDownloadServiceImpl implements IGkOnlineDownloadService
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String KEY_QUARK_ENABLED = "gk.download.quark.enabled";
    private static final String KEY_QUARK_ENDPOINT = "gk.download.quark.adapterEndpoint";
    private static final String KEY_QUARK_AUTH = "gk.download.quark.adapterAuth";
    private static final String KEY_QUARK_COOKIE = "gk.download.quark.cookie";
    private static final String KEY_QUARK_COOKIE_PARTS = "gk.download.quark.cookie.parts";
    private static final String KEY_QUARK_COOKIE_BUNDLES = "gk.download.quark.cookieBundles";
    private static final String KEY_QUARK_COOKIE_BUNDLES_PARTS = "gk.download.quark.cookieBundles.parts";
    private static final String KEY_QUARK_USER_AGENT = "gk.download.quark.userAgent";
    private static final String KEY_QUARK_TIMEOUT = "gk.download.quark.timeoutMs";
    private static final String KEY_QUARK_AUTH_ENCRYPT = "gk.download.quark.authEncryptKey";
    private static final String QUARK_TOKEN_URL = "https://drive-pc.quark.cn/1/clouddrive/share/sharepage/token?pr=ucpro&fr=pc";
    private static final String QUARK_DETAIL_URL = "https://drive-pc.quark.cn/1/clouddrive/share/sharepage/detail";
    private static final String QUARK_DOWNLOAD_URL = "https://drive.quark.cn/1/clouddrive/file/download?pr=ucpro&fr=pc&ve=2.1.5";
    private static final String QUARK_SHARE_SAVE_URL = "https://drive.quark.cn/1/clouddrive/share/sharepage/save";
    private static final String QUARK_TASK_URL = "https://drive-pc.quark.cn/1/clouddrive/task?pr=ucpro&fr=pc";
    private static final String QUARK_FILE_SORT_URL = "https://drive-pc.quark.cn/1/clouddrive/file/sort";
    private static final int QUARK_DOWNLOAD_BATCH_SIZE = 15;
    private static final int QUARK_MAX_SCAN_FILES = 300;

    private static final String DEFAULT_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0 Safari/537.36";
    private static final String DEFAULT_QUARK_API_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) quark-cloud-drive/2.5.56 Chrome/100.0.4896.160 Electron/18.3.5.12-a038f7b798 Safari/537.36 Channel/pckk_other_ch";
    private static final String DEFAULT_AUTH_ENCRYPT_KEY = "nfd_auth_key2026";
    private static final String DEFAULT_QUARK_ENDPOINT = "http://127.0.0.1:6400/json/parser";
    private static final int DEFAULT_TIMEOUT_MS = 10000;
    private static final int CONFIG_SEGMENT_SIZE = 450;
    private static final long SUCCESS_CACHE_TTL_MS = 3L * 60L * 1000L;
    private static final long FAILURE_CACHE_TTL_MS = 30L * 1000L;
    private static final long IMPORT_TOKEN_TTL_MS = 10L * 60L * 1000L;
    private static final Pattern COOKIE_HEADER_PATTERN = Pattern.compile("(?im)^cookie\\s*:\\s*(.+)$");
    private static final Pattern USER_AGENT_HEADER_PATTERN = Pattern.compile("(?im)^user-agent\\s*:\\s*(.+)$");
    private static final String QUARK_COOKIE_SCOPE_ROOT = "root";
    private static final String QUARK_COOKIE_SCOPE_PAN = "pan";
    private static final String QUARK_COOKIE_SCOPE_DRIVE = "drive";
    private static final String QUARK_COOKIE_SCOPE_DRIVE_PC = "drivePc";
    private static final String QUARK_COOKIE_SCOPE_UOP = "uop";
    private static final String QUARK_COOKIE_SCOPE_SU = "su";

    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<String, CacheEntry>();
    private final ConcurrentHashMap<String, ImportTokenEntry> importTokens = new ConcurrentHashMap<String, ImportTokenEntry>();

    @Autowired
    private ISysConfigService sysConfigService;

    @Override
    public GkOnlineDownloadResult prepareDownload(String sourceUrl)
    {
        String normalizedUrl = normalize(sourceUrl);
        if (StringUtils.isBlank(normalizedUrl))
        {
            return unavailable("DOWNLOAD_URL_MISSING", "当前资源暂未提供下载地址。", normalizedUrl, "unknown");
        }
        if (supportsDirectDownload(normalizedUrl))
        {
            GkOnlineDownloadResult result = available(normalizedUrl, normalizedUrl, "ONLINE_DOWNLOAD_READY",
                "已准备浏览器下载。", "direct");
            result.setSourceType("direct");
            return result;
        }
        if (isQuarkShare(normalizedUrl))
        {
            GkOnlineDownloadResult packageHint = inspectQuarkPackageDownload(normalizedUrl);
            if (packageHint != null)
            {
                return packageHint;
            }
            return resolveQuarkShare(normalizedUrl);
        }
        return unavailable("SHARE_LINK_ONLY", "当前资源仍需通过网盘转存，请使用转存按钮。", normalizedUrl, "share");
    }

    @Override
    public GkOnlineDownloadResult prepareQuarkPackageDownload(String sourceUrl)
    {
        String normalizedUrl = normalize(sourceUrl);
        if (StringUtils.isBlank(normalizedUrl) || !isQuarkShare(normalizedUrl))
        {
            return unavailable("UNSUPPORTED_SHARE_URL", "褰撳墠璧勬簮涓嶆槸鍙敤鐨勫じ鍏嬪垎浜摼鎺ャ€?", normalizedUrl, "quark");
        }
        return buildQuarkPackageDownload(normalizedUrl);
    }

    @Override
    public GkOnlineDownloadResult testQuarkAdapter(String shareUrl)
    {
        String normalizedUrl = normalize(shareUrl);
        if (StringUtils.isBlank(normalizedUrl))
        {
            return unavailable("TEST_URL_MISSING", "请先填写夸克分享链接。", normalizedUrl, "quark");
        }
        if (!isQuarkShare(normalizedUrl))
        {
            return unavailable("UNSUPPORTED_SHARE_URL", "当前仅支持测试夸克分享链接。", normalizedUrl, "quark");
        }
        return resolveQuarkShare(normalizedUrl);
    }

    @Override
    public Map<String, String> getQuarkSettings()
    {
        Map<String, String> settings = new LinkedHashMap<String, String>();
        settings.put("quarkEnabled", defaultIfBlank(sysConfigService.selectConfigByKey(KEY_QUARK_ENABLED), "1"));
        settings.put("quarkEndpoint", defaultIfBlank(sysConfigService.selectConfigByKey(KEY_QUARK_ENDPOINT), DEFAULT_QUARK_ENDPOINT));
        settings.put("quarkAuth", defaultIfBlank(sysConfigService.selectConfigByKey(KEY_QUARK_AUTH), ""));
        settings.put("quarkCookie", readLongConfig(KEY_QUARK_COOKIE, KEY_QUARK_COOKIE_PARTS));
        settings.put("quarkCookieBundles", readLongConfig(KEY_QUARK_COOKIE_BUNDLES, KEY_QUARK_COOKIE_BUNDLES_PARTS));
        settings.put("quarkUserAgent", defaultIfBlank(sysConfigService.selectConfigByKey(KEY_QUARK_USER_AGENT), DEFAULT_USER_AGENT));
        settings.put("quarkTimeoutMs", defaultIfBlank(sysConfigService.selectConfigByKey(KEY_QUARK_TIMEOUT), String.valueOf(DEFAULT_TIMEOUT_MS)));
        settings.put("quarkAuthEncryptKey", defaultIfBlank(sysConfigService.selectConfigByKey(KEY_QUARK_AUTH_ENCRYPT), DEFAULT_AUTH_ENCRYPT_KEY));
        return settings;
    }

    @Override
    public void saveQuarkSettings(Map<String, String> settings, String operator)
    {
        upsertConfig(KEY_QUARK_ENABLED, "夸克直链解析开关", normalize(settings.get("quarkEnabled")), operator, "H5 在线下载夸克解析开关");
        upsertConfig(KEY_QUARK_ENDPOINT, "夸克解析接口地址", defaultIfBlank(normalize(settings.get("quarkEndpoint")), DEFAULT_QUARK_ENDPOINT), operator, "H5 在线下载夸克解析接口");
        upsertConfig(KEY_QUARK_AUTH, "夸克解析接口认证", normalize(settings.get("quarkAuth")), operator, "H5 在线下载夸克解析接口认证");
        writeLongConfig(KEY_QUARK_COOKIE, KEY_QUARK_COOKIE_PARTS, "夸克解析 Cookie", normalize(settings.get("quarkCookie")), operator, "H5 在线下载夸克登录态 Cookie");
        writeLongConfig(KEY_QUARK_COOKIE_BUNDLES, KEY_QUARK_COOKIE_BUNDLES_PARTS, "夸克解析 Cookie 作用域集合", normalize(settings.get("quarkCookieBundles")), operator, "H5 在线下载夸克分域登录态 Cookie");
        upsertConfig(KEY_QUARK_USER_AGENT, "夸克解析 User-Agent", normalize(settings.get("quarkUserAgent")), operator, "H5 在线下载夸克解析请求头");
        upsertConfig(KEY_QUARK_TIMEOUT, "夸克解析超时时间", normalizeTimeout(settings.get("quarkTimeoutMs")), operator, "H5 在线下载夸克解析超时时间");
        upsertConfig(KEY_QUARK_AUTH_ENCRYPT, "夸克解析认证加密密钥", normalizeAuthEncryptKey(settings.get("quarkAuthEncryptKey")), operator, "H5 在线下载夸克解析 auth 加密密钥");
        sysConfigService.resetConfigCache();
        cache.clear();
    }

    @Override
    public Map<String, Object> getQuarkParserStatus()
    {
        Map<String, Object> status = new LinkedHashMap<String, Object>();
        String endpoint = getQuarkSettings().get("quarkEndpoint");
        String healthUrl = buildHealthUrl(endpoint);
        status.put("endpoint", endpoint);
        status.put("healthUrl", healthUrl);
        status.put("healthy", Boolean.FALSE);
        status.put("message", "解析服务未连接");

        HttpURLConnection connection = null;
        try
        {
            connection = (HttpURLConnection) new URL(healthUrl).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(2500);
            connection.setReadTimeout(2500);
            connection.setRequestProperty("Accept", "application/json,text/plain,*/*");
            int statusCode = connection.getResponseCode();
            String body = readBody(statusCode >= 400 ? connection.getErrorStream() : connection.getInputStream());
            boolean ok = statusCode >= 200 && statusCode < 300 && StringUtils.containsIgnoreCase(body, "ok");
            status.put("healthy", Boolean.valueOf(ok));
            status.put("statusCode", Integer.valueOf(statusCode));
            status.put("message", ok ? "解析服务运行正常" : "解析服务已响应，但状态异常");
            status.put("body", body);
            return status;
        }
        catch (Exception ex)
        {
            status.put("message", "解析服务未启动或暂时不可达");
            status.put("error", ex.getMessage());
            return status;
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
    public Map<String, String> extractHeadersFromRawText(String rawText)
    {
        Map<String, String> result = new LinkedHashMap<String, String>();
        result.put("cookie", extractHeaderValue(rawText, COOKIE_HEADER_PATTERN));
        result.put("userAgent", extractHeaderValue(rawText, USER_AGENT_HEADER_PATTERN));
        return result;
    }

    @Override
    public String createQuarkImportToken(String operator)
    {
        cleanupImportTokens();
        String token = UUID.randomUUID().toString().replace("-", "");
        ImportTokenEntry entry = new ImportTokenEntry();
        entry.operator = defaultIfBlank(operator, "system");
        entry.expiresAt = System.currentTimeMillis() + IMPORT_TOKEN_TTL_MS;
        importTokens.put(token, entry);
        return token;
    }

    @Override
    public boolean importQuarkCookieByToken(String token, String cookie, String userAgent, String cookieBundles)
    {
        cleanupImportTokens();
        String normalizedToken = normalize(token);
        ImportTokenEntry entry = importTokens.remove(normalizedToken);
        if (entry == null || entry.expiresAt <= System.currentTimeMillis())
        {
            return false;
        }
        Map<String, String> settings = getQuarkSettings();
        settings.put("quarkEnabled", "0");
        settings.put("quarkEndpoint", defaultIfBlank(normalize(settings.get("quarkEndpoint")), DEFAULT_QUARK_ENDPOINT));
        settings.put("quarkAuthEncryptKey", defaultIfBlank(normalize(settings.get("quarkAuthEncryptKey")), DEFAULT_AUTH_ENCRYPT_KEY));
        settings.put("quarkCookie", normalize(cookie));
        settings.put("quarkCookieBundles", normalize(cookieBundles));
        if (StringUtils.isNotBlank(normalize(userAgent)))
        {
            settings.put("quarkUserAgent", normalize(userAgent));
        }
        saveQuarkSettings(settings, entry.operator);
        return true;
    }

    private GkOnlineDownloadResult inspectQuarkPackageDownload(String shareUrl)
    {
        Map<String, String> settings = getQuarkSettings();
        if (StringUtils.isBlank(normalize(settings.get("quarkCookie")))
            || !"0".equals(normalize(settings.get("quarkEnabled"))))
        {
            return null;
        }
        try
        {
            QuarkShareContext context = createQuarkShareContext(shareUrl, settings);
            JsonNode rootList = requestQuarkDetailList(context, "0");
            if (rootList == null || !rootList.isArray() || !shouldPackageQuarkRoot(rootList))
            {
                return null;
            }
            GkOnlineDownloadResult result = available(shareUrl, "", "ONLINE_DOWNLOAD_READY", "夸克目录下载已准备就绪。", "quark");
            result.setPackageDownload(true);
            result.setPackageName(resolveQuarkPackageName(rootList, shareUrl));
            result.setDownloadHeaders(buildQuarkCommonHeaders(settings));
            return result;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private GkOnlineDownloadResult buildQuarkPackageDownload(String shareUrl)
    {
        Map<String, String> settings = getQuarkSettings();
        if (StringUtils.isBlank(normalize(settings.get("quarkCookie"))))
        {
            return unavailable("QUARK_COOKIE_MISSING", "后台还没有收到夸克登录态，请先在下载策略里同步一次登录。", shareUrl, "quark");
        }
        if (!"0".equals(normalize(settings.get("quarkEnabled"))))
        {
            return unavailable("QUARK_ADAPTER_DISABLED", "夸克在线下载当前处于关闭状态，请先在下载策略中启用。", shareUrl, "quark");
        }
        String stage = "init";
        try
        {
            stage = "create-context";
            QuarkShareContext context = createQuarkShareContext(shareUrl, settings);
            stage = "read-share-root";
            JsonNode rootList = requestQuarkDetailList(context, "0");
            if (rootList == null || !rootList.isArray() || rootList.size() == 0)
            {
                return unavailable("QUARK_PARSE_FAILED", "夸克分享目录当前为空，暂时无法在线下载。", shareUrl, "quark");
            }
            if (!shouldPackageQuarkRoot(rootList))
            {
                return resolveQuarkShare(shareUrl);
            }

            stage = "scan-share-tree";
            List<GkOnlineDownloadEntry> shareEntries = new ArrayList<GkOnlineDownloadEntry>();
            collectQuarkEntries(context, rootList, shareEntries, new HashSet<String>());
            if (shareEntries.size() == 1)
            {
                GkOnlineDownloadResult singleFileResult = resolveQuarkShare(shareUrl);
                if (singleFileResult.isAvailable() && isDirectResolvedUrl(singleFileResult.getDirectUrl()))
                {
                    shareEntries.get(0).setDirectUrl(singleFileResult.getDirectUrl());
                    GkOnlineDownloadResult packageResult = available(shareUrl, "", "ONLINE_DOWNLOAD_READY", "夸克目录打包下载已准备就绪。", "quark");
                    packageResult.setPackageDownload(true);
                    packageResult.setPackageName(resolveQuarkPackageName(rootList, shareUrl));
                    packageResult.setPackageEntries(shareEntries);
                    packageResult.setDownloadHeaders(singleFileResult.getDownloadHeaders());
                    cacheResult(shareUrl, packageResult, SUCCESS_CACHE_TTL_MS);
                    return packageResult;
                }
            }
            if (!shareEntries.isEmpty())
            {
                try
                {
                    resolveQuarkEntryDownloadUrls(context, shareEntries);
                    boolean fullyResolved = true;
                    for (GkOnlineDownloadEntry entry : shareEntries)
                    {
                        if (!isDirectResolvedUrl(entry.getDirectUrl()))
                        {
                            fullyResolved = false;
                            break;
                        }
                    }
                    if (fullyResolved)
                    {
                        GkOnlineDownloadResult packageResult = available(shareUrl, "", "ONLINE_DOWNLOAD_READY", "夸克目录打包下载已准备就绪。", "quark");
                        packageResult.setPackageDownload(true);
                        packageResult.setPackageName(resolveQuarkPackageName(rootList, shareUrl));
                        packageResult.setPackageEntries(shareEntries);
                        packageResult.setDownloadHeaders(buildQuarkCommonHeaders(settings));
                        cacheResult(shareUrl, packageResult, SUCCESS_CACHE_TTL_MS);
                        return packageResult;
                    }
                }
                catch (Exception ignored)
                {
                }
            }

            stage = "save-share-root";
            List<SavedQuarkRoot> savedRoots = saveQuarkShareRoots(context, rootList);
            if (savedRoots.isEmpty())
            {
                return unavailable("QUARK_PARSE_FAILED", "夸克目录已识别，但保存到管理员网盘失败。", shareUrl, "quark");
            }

            stage = "scan-saved-drive";
            List<GkOnlineDownloadEntry> entries = new ArrayList<GkOnlineDownloadEntry>();
            Set<String> visitedDirs = new HashSet<String>();
            for (SavedQuarkRoot savedRoot : savedRoots)
            {
                if (savedRoot.dir)
                {
                    collectQuarkDriveDirectory(context, savedRoot.savedFid, savedRoot.basePath, entries, visitedDirs);
                }
                else
                {
                    GkOnlineDownloadEntry entry = new GkOnlineDownloadEntry();
                    entry.setFid(savedRoot.savedFid);
                    entry.setFileName(savedRoot.fileName);
                    entry.setRelativePath(savedRoot.basePath);
                    entries.add(entry);
                }
            }
            if (entries.isEmpty())
            {
                return unavailable("QUARK_PARSE_FAILED", "夸克目录里没有找到可下载文件。", shareUrl, "quark");
            }

            stage = "resolve-direct-links";
            resolveQuarkEntryDownloadUrls(context, entries);
            for (GkOnlineDownloadEntry entry : entries)
            {
                if (!isDirectResolvedUrl(entry.getDirectUrl()))
                {
                    return unavailable("QUARK_PARSE_FAILED", "夸克目录里仍有文件未拿到直链，暂时无法整包下载。", shareUrl, "quark");
                }
            }

            GkOnlineDownloadResult result = available(shareUrl, "", "ONLINE_DOWNLOAD_READY", "夸克目录打包下载已准备就绪。", "quark");
            result.setPackageDownload(true);
            result.setPackageName(resolveQuarkPackageName(rootList, shareUrl));
            result.setPackageEntries(entries);
            result.setDownloadHeaders(buildQuarkCommonHeaders(settings));
            cacheResult(shareUrl, result, SUCCESS_CACHE_TTL_MS);
            return result;
        }
        catch (Exception ex)
        {
            return unavailable("QUARK_PARSE_FAILED", "夸克目录打包准备失败[" + stage + "]：" + firstNonBlank(ex.getMessage(), "未知错误"), shareUrl, "quark");
        }
    }

    private QuarkShareContext createQuarkShareContext(String shareUrl, Map<String, String> settings) throws Exception
    {
        URI uri = URI.create(shareUrl);
        String path = StringUtils.defaultString(uri.getPath());
        int marker = path.indexOf("/s/");
        if (marker < 0)
        {
            throw new IllegalArgumentException("invalid quark share path");
        }
        String pwdId = path.substring(marker + 3);
        int slashIndex = pwdId.indexOf('/');
        if (slashIndex >= 0)
        {
            pwdId = pwdId.substring(0, slashIndex);
        }
        pwdId = normalize(pwdId);
        if (StringUtils.isBlank(pwdId))
        {
            throw new IllegalArgumentException("missing quark pwd id");
        }
        String passcode = "";
        String query = StringUtils.defaultString(uri.getRawQuery());
        for (String item : query.split("&"))
        {
            if (item.startsWith("pwd="))
            {
                passcode = URLDecoder.decode(item.substring(4), StandardCharsets.UTF_8.name());
                break;
            }
        }
        String stoken = requestQuarkStoken(pwdId, passcode, settings);
        QuarkShareContext context = new QuarkShareContext();
        context.shareUrl = shareUrl;
        context.pwdId = pwdId;
        context.stoken = stoken;
        context.settings = settings;
        return context;
    }

    private String requestQuarkStoken(String pwdId, String passcode, Map<String, String> settings) throws Exception
    {
        HttpURLConnection connection = (HttpURLConnection) new URL(QUARK_TOKEN_URL).openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setConnectTimeout(resolveTimeout(settings.get("quarkTimeoutMs")));
        connection.setReadTimeout(resolveTimeout(settings.get("quarkTimeoutMs")));
        applyQuarkApiHeaders(connection, settings, QUARK_COOKIE_SCOPE_DRIVE_PC);
        ObjectNode body = OBJECT_MAPPER.createObjectNode();
        body.put("pwd_id", pwdId);
        body.put("passcode", defaultIfBlank(passcode, ""));
        writeJsonBody(connection, body.toString());
        int status = connection.getResponseCode();
        String responseText = readBody(status >= 400 ? connection.getErrorStream() : connection.getInputStream());
        connection.disconnect();
        JsonNode root = OBJECT_MAPPER.readTree(defaultIfBlank(responseText, "{}"));
        if (root.path("code").asInt(-1) != 0)
        {
            throw new IllegalStateException(firstNonBlank(readNodeText(root, "message"), "quark stoken request failed"));
        }
        String stoken = readNodeText(root.path("data"), "stoken");
        if (StringUtils.isBlank(stoken))
        {
            throw new IllegalStateException("quark stoken is empty");
        }
        return stoken;
    }

    private JsonNode requestQuarkDetailList(QuarkShareContext context, String pdirFid) throws Exception
    {
        StringBuilder builder = new StringBuilder(QUARK_DETAIL_URL);
        builder.append("?pr=ucpro&fr=pc");
        builder.append("&pwd_id=").append(urlEncode(context.pwdId));
        builder.append("&stoken=").append(urlEncode(context.stoken));
        builder.append("&pdir_fid=").append(urlEncode(defaultIfBlank(pdirFid, "0")));
        builder.append("&_page=1&_size=100&_fetch_total=1");
        HttpURLConnection connection = (HttpURLConnection) new URL(builder.toString()).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(resolveTimeout(context.settings.get("quarkTimeoutMs")));
        connection.setReadTimeout(resolveTimeout(context.settings.get("quarkTimeoutMs")));
        applyQuarkApiHeaders(connection, context.settings, QUARK_COOKIE_SCOPE_DRIVE_PC);
        int status = connection.getResponseCode();
        String responseText = readBody(status >= 400 ? connection.getErrorStream() : connection.getInputStream());
        connection.disconnect();
        JsonNode root = OBJECT_MAPPER.readTree(defaultIfBlank(responseText, "{}"));
        if (root.path("code").asInt(-1) != 0)
        {
            throw new IllegalStateException(firstNonBlank(readNodeText(root, "message"), "quark detail request failed"));
        }
        return root.path("data").path("list");
    }

    private boolean shouldPackageQuarkRoot(JsonNode rootList)
    {
        if (rootList == null || !rootList.isArray() || rootList.size() == 0)
        {
            return false;
        }
        if (rootList.size() > 1)
        {
            return true;
        }
        JsonNode first = rootList.get(0);
        return first != null && first.path("dir").asBoolean(false);
    }

    private String resolveQuarkPackageName(JsonNode rootList, String shareUrl)
    {
        if (rootList != null && rootList.isArray() && rootList.size() == 1)
        {
            JsonNode first = rootList.get(0);
            if (first != null && first.path("dir").asBoolean(false))
            {
                String name = sanitizeFilename(readNodeText(first, "file_name"));
                if (StringUtils.isNotBlank(name))
                {
                    return name;
                }
            }
        }
        String fallback = "quark-download";
        try
        {
            fallback = "quark-" + extractQuarkShareKey(shareUrl);
        }
        catch (Exception ignored)
        {
        }
        return sanitizeFilename(fallback);
    }

    private String extractQuarkShareKey(String shareUrl)
    {
        URI uri = URI.create(shareUrl);
        String path = StringUtils.defaultString(uri.getPath());
        int marker = path.indexOf("/s/");
        if (marker < 0)
        {
            return "download";
        }
        String key = path.substring(marker + 3);
        int slashIndex = key.indexOf('/');
        if (slashIndex >= 0)
        {
            key = key.substring(0, slashIndex);
        }
        return defaultIfBlank(normalize(key), "download");
    }

    private void collectQuarkEntries(QuarkShareContext context, JsonNode rootList, List<GkOnlineDownloadEntry> entries, Set<String> visitedDirs) throws Exception
    {
        if (rootList == null || !rootList.isArray())
        {
            return;
        }
        boolean singleRootDir = rootList.size() == 1 && rootList.get(0).path("dir").asBoolean(false);
        for (JsonNode item : rootList)
        {
            if (item == null || item.isNull())
            {
                continue;
            }
            if (item.path("dir").asBoolean(false))
            {
                String dirName = sanitizeZipPathSegment(readNodeText(item, "file_name"));
                String basePath = singleRootDir ? dirName : dirName;
                collectQuarkDirectory(context, readNodeText(item, "fid"), basePath, entries, visitedDirs);
            }
            else
            {
                appendQuarkFileEntry(item, "", entries);
            }
        }
    }

    private List<SavedQuarkRoot> saveQuarkShareRoots(QuarkShareContext context, JsonNode rootList) throws Exception
    {
        ObjectNode body = OBJECT_MAPPER.createObjectNode();
        ArrayNode fidList = body.putArray("fid_list");
        ArrayNode tokenList = body.putArray("fid_token_list");
        List<JsonNode> rootNodes = new ArrayList<JsonNode>();
        for (JsonNode item : rootList)
        {
            if (item == null || item.isNull())
            {
                continue;
            }
            String fid = readNodeText(item, "fid");
            String token = readNodeText(item, "share_fid_token");
            if (StringUtils.isBlank(fid) || StringUtils.isBlank(token))
            {
                continue;
            }
            fidList.add(fid);
            tokenList.add(token);
            rootNodes.add(item);
        }
        body.put("to_pdir_fid", "0");
        body.put("pwd_id", context.pwdId);
        body.put("stoken", context.stoken);
        body.put("pdir_fid", "0");
        body.put("scene", "link");

        HttpURLConnection connection = (HttpURLConnection) new URL(buildQuarkShareSaveUrl()).openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setConnectTimeout(resolveTimeout(context.settings.get("quarkTimeoutMs")));
        connection.setReadTimeout(resolveTimeout(context.settings.get("quarkTimeoutMs")));
        applyQuarkApiHeaders(connection, context.settings, QUARK_COOKIE_SCOPE_DRIVE);
        writeJsonBody(connection, body.toString());
        int status = connection.getResponseCode();
        String responseText = readBody(status >= 400 ? connection.getErrorStream() : connection.getInputStream());
        connection.disconnect();
        JsonNode root = OBJECT_MAPPER.readTree(defaultIfBlank(responseText, "{}"));
        if (root.path("code").asInt(-1) != 0)
        {
            throw new IllegalStateException(firstNonBlank(readNodeText(root, "message"), "quark share save failed"));
        }
        String taskId = readNodeText(root.path("data"), "task_id");
        if (StringUtils.isBlank(taskId))
        {
            throw new IllegalStateException("quark share save task id is empty");
        }
        List<String> savedFids = pollSavedQuarkTopFids(taskId, context.settings);
        List<SavedQuarkRoot> savedRoots = new ArrayList<SavedQuarkRoot>();
        for (int index = 0; index < savedFids.size() && index < rootNodes.size(); index++)
        {
            JsonNode original = rootNodes.get(index);
            SavedQuarkRoot savedRoot = new SavedQuarkRoot();
            savedRoot.savedFid = savedFids.get(index);
            savedRoot.dir = original.path("dir").asBoolean(false);
            savedRoot.fileName = sanitizeZipPathSegment(readNodeText(original, "file_name"));
            savedRoot.basePath = savedRoot.fileName;
            savedRoots.add(savedRoot);
        }
        return savedRoots;
    }

    private List<String> pollSavedQuarkTopFids(String taskId, Map<String, String> settings) throws Exception
    {
        for (int attempt = 0; attempt < 12; attempt++)
        {
            String requestUrl = QUARK_TASK_URL + "&task_id=" + urlEncode(taskId);
            HttpURLConnection connection = (HttpURLConnection) new URL(requestUrl).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(resolveTimeout(settings.get("quarkTimeoutMs")));
            connection.setReadTimeout(resolveTimeout(settings.get("quarkTimeoutMs")));
            applyQuarkApiHeaders(connection, settings, QUARK_COOKIE_SCOPE_DRIVE);
            int status = connection.getResponseCode();
            String responseText = readBody(status >= 400 ? connection.getErrorStream() : connection.getInputStream());
            connection.disconnect();
            JsonNode root = OBJECT_MAPPER.readTree(defaultIfBlank(responseText, "{}"));
            if (root.path("code").asInt(-1) != 0)
            {
                throw new IllegalStateException(firstNonBlank(readNodeText(root, "message"), "quark task query failed"));
            }
            JsonNode data = root.path("data");
            int taskStatus = data.path("status").asInt(-1);
            if (taskStatus == 2)
            {
                List<String> savedFids = new ArrayList<String>();
                collectStringArray(savedFids, data.path("save_as").path("save_as_top_fids"));
                collectStringArray(savedFids, data.path("task_result").path("save_as_top_fids"));
                collectStringArray(savedFids, data.path("save_as_top_fids"));
                if (!savedFids.isEmpty())
                {
                    return savedFids;
                }
                throw new IllegalStateException("quark save finished but top folder fid is missing");
            }
            if (taskStatus == 3 || taskStatus == 4 || taskStatus < 0)
            {
                throw new IllegalStateException("quark save task failed");
            }
            Thread.sleep(800L);
        }
        throw new IllegalStateException("quark save task timeout");
    }

    private void collectStringArray(List<String> target, JsonNode source)
    {
        if (target == null || source == null || !source.isArray())
        {
            return;
        }
        for (JsonNode item : source)
        {
            String value = item == null ? "" : normalize(item.asText());
            if (StringUtils.isNotBlank(value) && !target.contains(value))
            {
                target.add(value);
            }
        }
    }

    private void collectQuarkDriveDirectory(QuarkShareContext context, String dirFid, String basePath, List<GkOnlineDownloadEntry> entries, Set<String> visitedDirs) throws Exception
    {
        String normalizedDirFid = normalize(dirFid);
        if (StringUtils.isBlank(normalizedDirFid) || !visitedDirs.add(normalizedDirFid))
        {
            return;
        }
        JsonNode childList = requestQuarkDriveList(context.settings, normalizedDirFid);
        if (childList == null || !childList.isArray())
        {
            return;
        }
        for (JsonNode item : childList)
        {
            if (item == null || item.isNull())
            {
                continue;
            }
            if (item.path("dir").asBoolean(false))
            {
                String childName = sanitizeZipPathSegment(readNodeText(item, "file_name"));
                collectQuarkDriveDirectory(context, readNodeText(item, "fid"), joinZipPath(basePath, childName), entries, visitedDirs);
            }
            else
            {
                GkOnlineDownloadEntry entry = new GkOnlineDownloadEntry();
                entry.setFid(readNodeText(item, "fid"));
                entry.setFileName(sanitizeZipPathSegment(readNodeText(item, "file_name")));
                entry.setRelativePath(joinZipPath(basePath, entry.getFileName()));
                entry.setSize(item.path("size").asLong(0L));
                entries.add(entry);
                if (entries.size() > QUARK_MAX_SCAN_FILES)
                {
                    throw new IllegalStateException("too many quark files");
                }
            }
        }
    }

    private JsonNode requestQuarkDriveList(Map<String, String> settings, String pdirFid) throws Exception
    {
        StringBuilder builder = new StringBuilder(QUARK_FILE_SORT_URL);
        builder.append("?pr=ucpro&fr=pc");
        builder.append("&pdir_fid=").append(urlEncode(defaultIfBlank(pdirFid, "0")));
        builder.append("&_page=1&_size=100&_fetch_total=0&_fetch_sub_dirs=1");
        HttpURLConnection connection = (HttpURLConnection) new URL(builder.toString()).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(resolveTimeout(settings.get("quarkTimeoutMs")));
        connection.setReadTimeout(resolveTimeout(settings.get("quarkTimeoutMs")));
        applyQuarkApiHeaders(connection, settings, QUARK_COOKIE_SCOPE_DRIVE_PC);
        int status = connection.getResponseCode();
        String responseText = readBody(status >= 400 ? connection.getErrorStream() : connection.getInputStream());
        connection.disconnect();
        JsonNode root = OBJECT_MAPPER.readTree(defaultIfBlank(responseText, "{}"));
        if (root.path("code").asInt(-1) != 0)
        {
            throw new IllegalStateException(firstNonBlank(readNodeText(root, "message"), "quark drive list request failed"));
        }
        return root.path("data").path("list");
    }

    private void collectQuarkDirectory(QuarkShareContext context, String dirFid, String basePath, List<GkOnlineDownloadEntry> entries, Set<String> visitedDirs) throws Exception
    {
        String normalizedDirFid = normalize(dirFid);
        if (StringUtils.isBlank(normalizedDirFid) || !visitedDirs.add(normalizedDirFid))
        {
            return;
        }
        JsonNode childList = requestQuarkDetailList(context, normalizedDirFid);
        if (childList == null || !childList.isArray())
        {
            return;
        }
        for (JsonNode item : childList)
        {
            if (item == null || item.isNull())
            {
                continue;
            }
            if (item.path("dir").asBoolean(false))
            {
                String childName = sanitizeZipPathSegment(readNodeText(item, "file_name"));
                collectQuarkDirectory(context, readNodeText(item, "fid"), joinZipPath(basePath, childName), entries, visitedDirs);
            }
            else
            {
                appendQuarkFileEntry(item, basePath, entries);
                if (entries.size() > QUARK_MAX_SCAN_FILES)
                {
                    throw new IllegalStateException("too many quark files");
                }
            }
        }
    }

    private void appendQuarkFileEntry(JsonNode item, String basePath, List<GkOnlineDownloadEntry> entries)
    {
        String fid = readNodeText(item, "fid");
        String fileName = sanitizeZipPathSegment(readNodeText(item, "file_name"));
        if (StringUtils.isBlank(fid) || StringUtils.isBlank(fileName))
        {
            return;
        }
        GkOnlineDownloadEntry entry = new GkOnlineDownloadEntry();
        entry.setFid(fid);
        entry.setFileName(fileName);
        entry.setRelativePath(joinZipPath(basePath, fileName));
        entry.setSize(item.path("size").asLong(0L));
        entries.add(entry);
    }

    private void resolveQuarkEntryDownloadUrls(QuarkShareContext context, List<GkOnlineDownloadEntry> entries) throws Exception
    {
        Map<String, GkOnlineDownloadEntry> entryMap = new LinkedHashMap<String, GkOnlineDownloadEntry>();
        List<String> batch = new ArrayList<String>();
        for (GkOnlineDownloadEntry entry : entries)
        {
            entryMap.put(entry.getFid(), entry);
            batch.add(entry.getFid());
            if (batch.size() >= QUARK_DOWNLOAD_BATCH_SIZE)
            {
                applyQuarkDownloadBatch(context, batch, entryMap);
                batch.clear();
            }
        }
        if (!batch.isEmpty())
        {
            applyQuarkDownloadBatch(context, batch, entryMap);
        }
    }

    private void applyQuarkDownloadBatch(QuarkShareContext context, List<String> fileIds, Map<String, GkOnlineDownloadEntry> entryMap) throws Exception
    {
        JsonNode data = requestQuarkDownloadBatch(context, fileIds);
        if (data == null || !data.isArray())
        {
            throw new IllegalStateException("quark download batch response is empty");
        }
        for (JsonNode item : data)
        {
            String fid = readNodeText(item, "fid");
            String directUrl = readNodeText(item, "download_url");
            GkOnlineDownloadEntry entry = entryMap.get(fid);
            if (entry != null && isDirectResolvedUrl(directUrl))
            {
                entry.setDirectUrl(directUrl);
            }
        }
    }

    private JsonNode requestQuarkDownloadBatch(QuarkShareContext context, List<String> fileIds) throws Exception
    {
        HttpURLConnection connection = (HttpURLConnection) new URL(QUARK_DOWNLOAD_URL).openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setConnectTimeout(resolveTimeout(context.settings.get("quarkTimeoutMs")));
        connection.setReadTimeout(resolveTimeout(context.settings.get("quarkTimeoutMs")));
        applyQuarkApiHeaders(connection, context.settings, QUARK_COOKIE_SCOPE_DRIVE);

        ObjectNode body = OBJECT_MAPPER.createObjectNode();
        ArrayNode fids = body.putArray("fids");
        for (String fileId : fileIds)
        {
            fids.add(fileId);
        }
        writeJsonBody(connection, body.toString());
        int status = connection.getResponseCode();
        String responseText = readBody(status >= 400 ? connection.getErrorStream() : connection.getInputStream());
        connection.disconnect();
        JsonNode root = OBJECT_MAPPER.readTree(defaultIfBlank(responseText, "{}"));
        if (root.path("code").asInt(-1) != 0)
        {
            throw new IllegalStateException(firstNonBlank(readNodeText(root, "message"), "quark file download request failed"));
        }
        return root.path("data");
    }

    private String buildQuarkShareSaveUrl()
    {
        long now = System.currentTimeMillis();
        int dt = 800 + (int) (now % 9000L);
        return QUARK_SHARE_SAVE_URL
            + "?pr=ucpro&fr=pc&uc_param_str=&__dt="
            + dt
            + "&__t="
            + now;
    }

    private void applyQuarkApiHeaders(HttpURLConnection connection, Map<String, String> settings, String cookieScope)
    {
        connection.setRequestProperty("Accept", "application/json, text/plain, */*");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Origin", "https://pan.quark.cn");
        connection.setRequestProperty("Referer", "https://pan.quark.cn/");
        connection.setRequestProperty("User-Agent", resolveQuarkApiUserAgent(settings));
        String cookie = resolveQuarkCookieForScope(settings, cookieScope);
        if (StringUtils.isNotBlank(cookie))
        {
            connection.setRequestProperty("Cookie", cookie);
        }
    }

    private Map<String, String> buildQuarkCommonHeaders(Map<String, String> settings)
    {
        Map<String, String> headers = new LinkedHashMap<String, String>();
        headers.put("User-Agent", resolveQuarkApiUserAgent(settings));
        headers.put("Referer", "https://pan.quark.cn/");
        headers.put("Origin", "https://pan.quark.cn");
        headers.put("Accept", "*/*");
        String cookie = resolveQuarkCookieForScope(settings, QUARK_COOKIE_SCOPE_DRIVE);
        if (StringUtils.isNotBlank(cookie))
        {
            headers.put("Cookie", cookie);
        }
        return headers;
    }

    private String resolveQuarkCookieForScope(Map<String, String> settings, String scope)
    {
        String cookie = readCookieBundle(settings, scope);
        if (StringUtils.isNotBlank(cookie))
        {
            return cookie;
        }
        return normalize(settings.get("quarkCookie"));
    }

    private String readCookieBundle(Map<String, String> settings, String scope)
    {
        if (settings == null || StringUtils.isBlank(scope))
        {
            return "";
        }
        String raw = normalize(settings.get("quarkCookieBundles"));
        if (StringUtils.isBlank(raw))
        {
            return "";
        }
        try
        {
            JsonNode root = OBJECT_MAPPER.readTree(raw);
            if (root == null || !root.isObject())
            {
                return "";
            }
            JsonNode value = root.get(scope);
            return value == null || value.isNull() ? "" : normalize(value.asText());
        }
        catch (Exception ignored)
        {
            return "";
        }
    }

    private void writeJsonBody(HttpURLConnection connection, String body) throws Exception
    {
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(connection.getOutputStream(), StandardCharsets.UTF_8)))
        {
            writer.write(defaultIfBlank(body, "{}"));
            writer.flush();
        }
    }

    private String sanitizeZipPathSegment(String value)
    {
        return sanitizeFilename(defaultIfBlank(value, "").replace("/", "").replace("\\", ""));
    }

    private String resolveQuarkApiUserAgent(Map<String, String> settings)
    {
        String configured = normalize(settings == null ? "" : settings.get("quarkUserAgent"));
        if (StringUtils.containsIgnoreCase(configured, "quark-cloud-drive"))
        {
            return configured;
        }
        return DEFAULT_QUARK_API_USER_AGENT;
    }

    private String joinZipPath(String basePath, String name)
    {
        String base = normalize(basePath).replace("\\", "/");
        String child = normalize(name).replace("\\", "/");
        if (StringUtils.isBlank(base))
        {
            return child;
        }
        if (StringUtils.isBlank(child))
        {
            return base;
        }
        return base + "/" + child;
    }

    private GkOnlineDownloadResult resolveQuarkShare(String shareUrl)
    {
        CacheEntry cached = cache.get(shareUrl);
        if (cached != null && cached.expiresAt > System.currentTimeMillis())
        {
            return cached.result;
        }

        Map<String, String> settings = getQuarkSettings();
        String endpoint = normalize(settings.get("quarkEndpoint"));
        if (StringUtils.isBlank(endpoint))
        {
            GkOnlineDownloadResult result = unavailable("QUARK_ENDPOINT_MISSING", "后台尚未配置夸克解析接口，请先在下载策略中完成设置。", shareUrl, "quark");
            cacheResult(shareUrl, result, FAILURE_CACHE_TTL_MS);
            return result;
        }
        if (StringUtils.isBlank(normalize(settings.get("quarkCookie"))))
        {
            GkOnlineDownloadResult result = unavailable("QUARK_COOKIE_MISSING", "后台还没有收到夸克登录态，请先在下载策略里同步一次登录。", shareUrl, "quark");
            cacheResult(shareUrl, result, FAILURE_CACHE_TTL_MS);
            return result;
        }
        if (!"0".equals(normalize(settings.get("quarkEnabled"))))
        {
            GkOnlineDownloadResult result = unavailable("QUARK_ADAPTER_DISABLED", "夸克在线下载当前处于关闭状态，请先在下载策略中启用。", shareUrl, "quark");
            cacheResult(shareUrl, result, FAILURE_CACHE_TTL_MS);
            return result;
        }

        try
        {
            String requestUrl = buildRequestUrl(endpoint, shareUrl, settings);
            HttpURLConnection connection = (HttpURLConnection) new URL(requestUrl).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(resolveTimeout(settings.get("quarkTimeoutMs")));
            connection.setReadTimeout(resolveTimeout(settings.get("quarkTimeoutMs")));
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/json,text/plain,*/*");
            connection.setRequestProperty("User-Agent", defaultIfBlank(settings.get("quarkUserAgent"), DEFAULT_USER_AGENT));

            String cookie = normalize(settings.get("quarkCookie"));
            if (StringUtils.isNotBlank(cookie))
            {
                connection.setRequestProperty("Cookie", cookie);
                connection.setRequestProperty("X-Quark-Cookie", cookie);
            }

            int status = connection.getResponseCode();
            String location = connection.getHeaderField("Location");
            if (isDirectResolvedUrl(location))
            {
                GkOnlineDownloadResult result = available(shareUrl, location, "ONLINE_DOWNLOAD_READY", "夸克解析成功，已准备浏览器下载。", "quark");
                result.setDownloadHeaders(new LinkedHashMap<String, String>());
                cacheResult(shareUrl, result, SUCCESS_CACHE_TTL_MS);
                connection.disconnect();
                return result;
            }

            String responseText = readBody(status >= 400 ? connection.getErrorStream() : connection.getInputStream());
            String contentType = StringUtils.defaultString(connection.getContentType()).toLowerCase();
            connection.disconnect();

            String resolvedUrl = extractResolvedUrl(responseText, contentType);
            Map<String, String> downloadHeaders = extractDownloadHeaders(responseText, contentType);
            if (isDirectResolvedUrl(resolvedUrl))
            {
                GkOnlineDownloadResult result = available(shareUrl, resolvedUrl, "ONLINE_DOWNLOAD_READY", "夸克解析成功，已准备浏览器下载。", "quark");
                result.setDownloadHeaders(downloadHeaders);
                cacheResult(shareUrl, result, SUCCESS_CACHE_TTL_MS);
                return result;
            }

            String detail = extractDetail(responseText, contentType);
            GkOnlineDownloadResult result = unavailable("QUARK_PARSE_FAILED",
                StringUtils.defaultIfBlank(detail, "夸克解析暂时失败，请稍后重试或使用转存。"), shareUrl, "quark");
            cacheResult(shareUrl, result, FAILURE_CACHE_TTL_MS);
            return result;
        }
        catch (Exception ex)
        {
            GkOnlineDownloadResult result = unavailable("QUARK_PARSE_FAILED", "夸克解析暂时不可用，请稍后重试或使用转存。", shareUrl, "quark");
            cacheResult(shareUrl, result, FAILURE_CACHE_TTL_MS);
            return result;
        }
    }

    private String buildRequestUrl(String endpoint, String shareUrl, Map<String, String> settings)
    {
        StringBuilder builder = new StringBuilder(endpoint);
        builder.append(endpoint.contains("?") ? "&" : "?");
        builder.append("url=").append(urlEncode(shareUrl));

        String serviceAuth = normalize(settings.get("quarkAuth"));
        String cookie = normalize(settings.get("quarkCookie"));
        String authEncryptKey = normalizeAuthEncryptKey(settings.get("quarkAuthEncryptKey"));
        String authPayload = buildParserAuthPayload(cookie, authEncryptKey);

        if (StringUtils.contains(endpoint, "/json/parser") || StringUtils.contains(endpoint, "/parser"))
        {
            if (StringUtils.isNotBlank(authPayload))
            {
                builder.append("&auth=").append(urlEncode(authPayload));
            }
            else if (StringUtils.isNotBlank(serviceAuth))
            {
                builder.append("&auth=").append(urlEncode(serviceAuth));
            }
        }
        else if (StringUtils.isNotBlank(serviceAuth))
        {
            builder.append("&auth=").append(urlEncode(serviceAuth));
        }

        return builder.toString();
    }

    private String buildHealthUrl(String endpoint)
    {
        String normalized = defaultIfBlank(normalize(endpoint), DEFAULT_QUARK_ENDPOINT);
        if (normalized.contains("/json/parser"))
        {
            return normalized.replace("/json/parser", "/health");
        }
        if (normalized.contains("/parser"))
        {
            return normalized.replace("/parser", "/health");
        }
        if (normalized.endsWith("/"))
        {
            return normalized + "health";
        }
        return normalized + "/health";
    }

    private String buildParserAuthPayload(String cookieValue, String authEncryptKey)
    {
        String cookie = normalize(cookieValue);
        if (StringUtils.isBlank(cookie))
        {
            return "";
        }
        String json = "{\"authType\":\"cookie\",\"token\":" + quoteJson(cookie) + "}";
        try
        {
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            SecretKeySpec secretKeySpec = new SecretKeySpec(normalizeAuthEncryptKey(authEncryptKey).getBytes(StandardCharsets.UTF_8), "AES");
            cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec);
            return Base64.getEncoder().encodeToString(cipher.doFinal(json.getBytes(StandardCharsets.UTF_8)));
        }
        catch (GeneralSecurityException ex)
        {
            return "";
        }
    }

    private String quoteJson(String value)
    {
        return "\"" + defaultIfBlank(value, "")
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\r", "\\r")
            .replace("\n", "\\n") + "\"";
    }

    private String readBody(InputStream stream) throws Exception
    {
        if (stream == null)
        {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)))
        {
            String line;
            while ((line = reader.readLine()) != null)
            {
                builder.append(line);
            }
        }
        return builder.toString();
    }

    private String extractResolvedUrl(String responseText, String contentType)
    {
        String text = normalize(responseText);
        if (StringUtils.isBlank(text))
        {
            return "";
        }
        if (text.startsWith("http://") || text.startsWith("https://"))
        {
            return text;
        }
        if (contentType.contains("json") || (text.startsWith("{") && text.endsWith("}")))
        {
            try
            {
                JsonNode root = OBJECT_MAPPER.readTree(text);
                String direct = findDirectLink(root);
                if (isDirectResolvedUrl(direct))
                {
                    return direct;
                }
                JsonNode data = root.get("data");
                if (data != null)
                {
                    String dataDirect = findDirectLink(data);
                    if (isDirectResolvedUrl(dataDirect))
                    {
                        return dataDirect;
                    }
                }
            }
            catch (Exception ignored)
            {
            }
        }
        return "";
    }

    private Map<String, String> extractDownloadHeaders(String responseText, String contentType)
    {
        Map<String, String> headers = new LinkedHashMap<String, String>();
        String text = normalize(responseText);
        if (StringUtils.isBlank(text))
        {
            return headers;
        }
        if (!(contentType.contains("json") || (text.startsWith("{") && text.endsWith("}"))))
        {
            return headers;
        }
        try
        {
            JsonNode root = OBJECT_MAPPER.readTree(text);
            JsonNode data = root.path("data");
            collectHeaders(headers, root.path("downloadHeaders"));
            collectHeaders(headers, data.path("downloadHeaders"));
            collectHeaders(headers, data.path("otherParam").path("downloadHeaders"));
        }
        catch (Exception ignored)
        {
        }
        return headers;
    }

    private void collectHeaders(Map<String, String> target, JsonNode headersNode)
    {
        if (target == null || headersNode == null || headersNode.isMissingNode() || headersNode.isNull() || !headersNode.isObject())
        {
            return;
        }
        headersNode.fields().forEachRemaining(entry -> {
            String key = normalize(entry.getKey());
            String value = entry.getValue() == null ? "" : normalize(entry.getValue().asText());
            if (StringUtils.isNotBlank(key) && StringUtils.isNotBlank(value))
            {
                target.put(key, value);
            }
        });
    }

    private String findDirectLink(JsonNode node)
    {
        String[] candidates = new String[] {
            "directLink", "direct_link", "downloadUrl", "download_url", "directUrl", "url", "link", "downloadLink"
        };
        for (String key : candidates)
        {
            String value = readNodeText(node, key);
            if (isDirectResolvedUrl(value))
            {
                return value;
            }
        }
        return "";
    }

    private String extractDetail(String responseText, String contentType)
    {
        String text = normalize(responseText);
        if (StringUtils.isBlank(text))
        {
            return "";
        }
        if (contentType.contains("json") || (text.startsWith("{") && text.endsWith("}")))
        {
            try
            {
                JsonNode root = OBJECT_MAPPER.readTree(text);
                String detail = firstNonBlank(readNodeText(root, "detail"), readNodeText(root, "message"), readNodeText(root, "msg"));
                if (StringUtils.isNotBlank(detail))
                {
                    return detail;
                }
                JsonNode data = root.get("data");
                if (data != null)
                {
                    return firstNonBlank(readNodeText(data, "detail"), readNodeText(data, "message"), readNodeText(data, "msg"));
                }
            }
            catch (Exception ignored)
            {
            }
        }
        return text.length() > 120 ? text.substring(0, 120) : text;
    }

    private String readNodeText(JsonNode node, String fieldName)
    {
        if (node == null || StringUtils.isBlank(fieldName))
        {
            return "";
        }
        JsonNode value = node.get(fieldName);
        return value == null || value.isNull() ? "" : normalize(value.asText());
    }

    private boolean supportsDirectDownload(String url)
    {
        try
        {
            URI uri = URI.create(url);
            String host = StringUtils.defaultString(uri.getHost()).toLowerCase();
            String path = StringUtils.defaultString(uri.getPath()).toLowerCase();
            if (host.contains("pan.baidu.com")
                || host.contains("pan.quark.cn")
                || host.contains("pan.touchgal.net")
                || host.contains("123pan")
                || host.contains("123684")
                || host.contains("123865")
                || host.contains("aliyundrive")
                || host.contains("alipan.com"))
            {
                return false;
            }
            return !path.startsWith("/s/");
        }
        catch (Exception ex)
        {
            return false;
        }
    }

    private boolean isQuarkShare(String url)
    {
        try
        {
            URI uri = URI.create(url);
            String host = StringUtils.defaultString(uri.getHost()).toLowerCase();
            String path = StringUtils.defaultString(uri.getPath()).toLowerCase();
            return host.contains("pan.quark.cn") && path.startsWith("/s/");
        }
        catch (Exception ex)
        {
            return false;
        }
    }

    private boolean isDirectResolvedUrl(String url)
    {
        return StringUtils.isNotBlank(url) && supportsDirectDownload(url) && !StringUtils.containsIgnoreCase(url, "pan.quark.cn/s/");
    }

    private int resolveTimeout(String timeoutValue)
    {
        try
        {
            int timeout = Integer.parseInt(defaultIfBlank(timeoutValue, String.valueOf(DEFAULT_TIMEOUT_MS)));
            return timeout < 2000 ? DEFAULT_TIMEOUT_MS : Math.min(timeout, 30000);
        }
        catch (Exception ex)
        {
            return DEFAULT_TIMEOUT_MS;
        }
    }

    private String normalizeTimeout(String value)
    {
        return String.valueOf(resolveTimeout(value));
    }

    private String normalizeAuthEncryptKey(String value)
    {
        String key = defaultIfBlank(normalize(value), DEFAULT_AUTH_ENCRYPT_KEY);
        if (key.length() == 16)
        {
            return key;
        }
        if (key.length() > 16)
        {
            return key.substring(0, 16);
        }
        StringBuilder builder = new StringBuilder(key);
        while (builder.length() < 16)
        {
            builder.append('0');
        }
        return builder.toString();
    }

    private GkOnlineDownloadResult available(String shareUrl, String directUrl, String code, String detail, String provider)
    {
        GkOnlineDownloadResult result = new GkOnlineDownloadResult();
        result.setAvailable(true);
        result.setCode(code);
        result.setDetail(detail);
        result.setShareUrl(shareUrl);
        result.setDirectUrl(directUrl);
        result.setProvider(provider);
        result.setSourceType("adapter");
        return result;
    }

    private GkOnlineDownloadResult unavailable(String code, String detail, String shareUrl, String provider)
    {
        GkOnlineDownloadResult result = new GkOnlineDownloadResult();
        result.setAvailable(false);
        result.setCode(code);
        result.setDetail(detail);
        result.setShareUrl(shareUrl);
        result.setDirectUrl("");
        result.setProvider(provider);
        result.setSourceType("adapter");
        return result;
    }

    private void cacheResult(String shareUrl, GkOnlineDownloadResult result, long ttlMs)
    {
        CacheEntry entry = new CacheEntry();
        entry.result = result;
        entry.expiresAt = System.currentTimeMillis() + ttlMs;
        cache.put(shareUrl, entry);
    }

    private void cleanupImportTokens()
    {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, ImportTokenEntry> entry : importTokens.entrySet())
        {
            if (entry.getValue() == null || entry.getValue().expiresAt <= now)
            {
                importTokens.remove(entry.getKey());
            }
        }
    }

    private void writeLongConfig(String configKey, String partsConfigKey, String configName, String configValue, String operator, String remark)
    {
        String value = defaultIfBlank(configValue, "");
        int oldParts = 0;
        try
        {
            oldParts = Integer.parseInt(defaultIfBlank(sysConfigService.selectConfigByKey(partsConfigKey), "0"));
        }
        catch (Exception ignored)
        {
        }
        int parts = Math.max(1, (value.length() + CONFIG_SEGMENT_SIZE - 1) / CONFIG_SEGMENT_SIZE);
        upsertConfig(partsConfigKey, configName + " 分段数", String.valueOf(parts), operator, remark + " 分段数");
        if (parts == 1)
        {
            upsertConfig(configKey, configName, value, operator, remark);
        }
        else
        {
            upsertConfig(configKey, configName, "", operator, remark);
            for (int index = 0; index < parts; index++)
            {
                int start = index * CONFIG_SEGMENT_SIZE;
                int end = Math.min(value.length(), start + CONFIG_SEGMENT_SIZE);
                String key = configKey + "." + (index + 1);
                String name = configName + " 分段 " + (index + 1);
                upsertConfig(key, name, value.substring(start, end), operator, remark);
            }
        }
        if (oldParts > parts)
        {
            for (int index = parts; index < oldParts; index++)
            {
                upsertConfig(configKey + "." + (index + 1), configName + " 分段 " + (index + 1), "", operator, remark);
            }
        }
    }

    private String readLongConfig(String configKey, String partsConfigKey)
    {
        int parts = 0;
        try
        {
            parts = Integer.parseInt(defaultIfBlank(sysConfigService.selectConfigByKey(partsConfigKey), "0"));
        }
        catch (Exception ignored)
        {
        }
        String direct = normalize(sysConfigService.selectConfigByKey(configKey));
        if (parts <= 1)
        {
            return direct;
        }
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < parts; index++)
        {
            builder.append(defaultIfBlank(sysConfigService.selectConfigByKey(configKey + "." + (index + 1)), ""));
        }
        return normalize(builder.toString());
    }

    private void upsertConfig(String configKey, String configName, String configValue, String operator, String remark)
    {
        SysConfig existing = findConfigByKey(configKey);
        if (existing == null)
        {
            SysConfig created = new SysConfig();
            created.setConfigName(configName);
            created.setConfigKey(configKey);
            created.setConfigValue(defaultIfBlank(configValue, ""));
            created.setConfigType("N");
            created.setCreateBy(operator);
            created.setUpdateBy(operator);
            created.setRemark(remark);
            sysConfigService.insertConfig(created);
            return;
        }
        existing.setConfigName(configName);
        existing.setConfigValue(defaultIfBlank(configValue, ""));
        existing.setConfigType("N");
        existing.setUpdateBy(operator);
        existing.setRemark(remark);
        sysConfigService.updateConfig(existing);
    }

    private SysConfig findConfigByKey(String configKey)
    {
        SysConfig query = new SysConfig();
        query.setConfigKey(configKey);
        List<SysConfig> configs = sysConfigService.selectConfigList(query);
        return configs == null || configs.isEmpty() ? null : configs.get(0);
    }

    private String extractHeaderValue(String rawText, Pattern pattern)
    {
        Matcher matcher = pattern.matcher(defaultIfBlank(rawText, ""));
        if (!matcher.find())
        {
            return "";
        }
        return normalize(matcher.group(1));
    }

    private String urlEncode(String value)
    {
        try
        {
            return URLEncoder.encode(defaultIfBlank(value, ""), StandardCharsets.UTF_8.name());
        }
        catch (Exception ex)
        {
            return "";
        }
    }

    private String normalize(String value)
    {
        return StringUtils.trimToEmpty(value);
    }

    private String firstNonBlank(String... values)
    {
        if (values == null)
        {
            return "";
        }
        for (String value : values)
        {
            if (StringUtils.isNotBlank(value))
            {
                return value;
            }
        }
        return "";
    }

    private String defaultIfBlank(String value, String fallback)
    {
        return StringUtils.defaultIfBlank(value, fallback);
    }

    private String sanitizeFilename(String value)
    {
        return StringUtils.defaultString(value).replaceAll("[\\\\/:*?\"<>|]+", "").trim();
    }

    private static class QuarkShareContext
    {
        private String shareUrl;
        private String pwdId;
        private String stoken;
        private Map<String, String> settings;
    }

    private static class SavedQuarkRoot
    {
        private String savedFid;
        private String fileName;
        private String basePath;
        private boolean dir;
    }

    private static class CacheEntry
    {
        private GkOnlineDownloadResult result;
        private long expiresAt;
    }

    private static class ImportTokenEntry
    {
        private String operator;
        private long expiresAt;
    }
}
