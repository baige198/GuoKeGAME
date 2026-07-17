package com.ruoyi.web.controller.api;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.service.app.GkAppContentService;

@Anonymous
@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/api/app")
public class ApiAppContentController extends ApiBaseController
{
    @Autowired
    private GkAppContentService appContentService;

    @GetMapping({"/home/feed/", "/home/feed"})
    public ResponseEntity<?> home()
    {
        return ResponseEntity.ok(appContentService.buildHomeFeed());
    }

    @GetMapping({"/rank/overview/", "/rank/overview"})
    public ResponseEntity<?> rank()
    {
        return ResponseEntity.ok(appContentService.buildRankOverview());
    }

    @GetMapping({"/rank/hot-list/", "/rank/hot-list"})
    public ResponseEntity<?> hotList()
    {
        return ResponseEntity.ok(appContentService.buildHotList());
    }

    @GetMapping({"/search/discovery/", "/search/discovery"})
    public ResponseEntity<?> discovery()
    {
        return ResponseEntity.ok(appContentService.buildSearchDiscovery());
    }

    @GetMapping({"/search/results/", "/search/results"})
    public ResponseEntity<?> search(@RequestParam(value = "q", required = false) String keyword)
    {
        return ResponseEntity.ok(appContentService.buildSearchResults(keyword));
    }

    @GetMapping({"/messages/", "/messages"})
    public ResponseEntity<?> messages(@RequestParam(value = "page", required = false) Integer page,
                                      @RequestParam(value = "page_size", required = false) Integer pageSize)
    {
        return ResponseEntity.ok(appContentService.buildMessages(page, pageSize));
    }

    @PostMapping({"/messages/", "/messages"})
    public ResponseEntity<?> submitMessage(@RequestBody(required = false) Map<String, Object> payload)
    {
        try
        {
            return ResponseEntity.ok(appContentService.submitMessage(payload));
        }
        catch (Exception ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @GetMapping({"/content/{contentId}/detail/", "/content/{contentId}/detail"})
    public ResponseEntity<?> detail(@PathVariable("contentId") Long contentId, HttpServletRequest request)
    {
        try
        {
            SysUser user = getCurrentUser(request);
            return ResponseEntity.ok(appContentService.buildDetail(contentId, user == null ? null : user.getUserId()));
        }
        catch (Exception ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @PostMapping({"/content/{contentId}/transfer/", "/content/{contentId}/transfer"})
    public ResponseEntity<?> transfer(@PathVariable("contentId") Long contentId)
    {
        try
        {
            return ResponseEntity.ok(appContentService.recordDownload(contentId));
        }
        catch (Exception ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @PostMapping({"/content/{contentId}/favorite/", "/content/{contentId}/favorite"})
    public ResponseEntity<?> favorite(@PathVariable("contentId") Long contentId, HttpServletRequest request)
    {
        try
        {
            SysUser user = getCurrentUser(request);
            if (user == null)
            {
                return unauthorized();
            }
            return ResponseEntity.ok(appContentService.toggleFavorite(user.getUserId(), contentId));
        }
        catch (Exception ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @GetMapping({"/content/{contentId}/download-meta/", "/content/{contentId}/download-meta"})
    public ResponseEntity<?> downloadMeta(@PathVariable("contentId") Long contentId)
    {
        try
        {
            java.util.Map<String, Object> payload = new java.util.LinkedHashMap<String, Object>();
            payload.put("content_id", contentId);
            payload.put("download_url", appContentService.getDownloadUrl(contentId));
            payload.put("available", StringUtils.isNotBlank(appContentService.getDownloadUrl(contentId)));
            return ResponseEntity.ok(payload);
        }
        catch (Exception ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @GetMapping({"/content/{contentId}/download/", "/content/{contentId}/download"})
    public void download(@PathVariable("contentId") Long contentId, HttpServletResponse response)
    {
        String downloadUrl = appContentService.getDownloadUrl(contentId);
        if (StringUtils.isBlank(downloadUrl))
        {
            writeDownloadError(response);
            return;
        }
        if (!StringUtils.startsWithIgnoreCase(downloadUrl, "http://") && !StringUtils.startsWithIgnoreCase(downloadUrl, "https://"))
        {
            response.setStatus(HttpStatus.FOUND.value());
            response.setHeader(HttpHeaders.LOCATION, URI.create(downloadUrl).toString());
            return;
        }
        try
        {
            proxyRemoteDownload(downloadUrl, response);
        }
        catch (Exception ex)
        {
            String refreshedUrl = appContentService.refreshDownloadUrl(contentId);
            if (StringUtils.isNotBlank(refreshedUrl) && !StringUtils.equals(downloadUrl, refreshedUrl))
            {
                try
                {
                    proxyRemoteDownload(refreshedUrl, response);
                    return;
                }
                catch (Exception retryEx)
                {
                    writeDownloadError(response);
                    return;
                }
            }
            writeDownloadError(response);
        }
    }

    @GetMapping({"/image/proxy/", "/image/proxy"})
    public ResponseEntity<?> imageProxy(@RequestParam(value = "url", required = false) String url)
    {
        try
        {
            RemoteImage image = fetchRemoteImage(url);
            return ResponseEntity.ok()
                .contentType(image.mediaType)
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=86400")
                .body(image.bytes);
        }
        catch (Exception ex)
        {
            return ResponseEntity.badRequest().body("image preview failed");
        }
    }

    private Map<String, Object> downloadError()
    {
        java.util.Map<String, Object> body = new java.util.LinkedHashMap<String, Object>();
        body.put("detail", "No direct APK download URL is available.");
        body.put("code", "NO_APP_DOWNLOAD_URL");
        return body;
    }

    private void writeDownloadError(HttpServletResponse response)
    {
        try
        {
            response.reset();
            response.setStatus(HttpStatus.CONFLICT.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"detail\":\"No direct APK download URL is available.\",\"code\":\"NO_APP_DOWNLOAD_URL\"}");
        }
        catch (Exception ignored)
        {
        }
    }

    private void proxyRemoteDownload(String url, HttpServletResponse response) throws Exception
    {
        proxyRemoteDownload(url, response, 0);
    }

    private void proxyRemoteDownload(String url, HttpServletResponse response, int depth) throws Exception
    {
        if (depth > 3)
        {
            throw new IllegalStateException("too many download redirects");
        }
        URI uri = URI.create(url);
        String host = StringUtils.defaultString(uri.getHost()).toLowerCase();
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setInstanceFollowRedirects(true);
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(30 * 60 * 1000);
        connection.setRequestProperty("User-Agent", "Mozilla/5.0 GuoKeGAME App");
        connection.setRequestProperty("Accept", "application/vnd.android.package-archive,application/octet-stream,*/*");
        connection.setRequestProperty("Referer", imageReferer(host));
        int status = connection.getResponseCode();
        if (status >= 400)
        {
            connection.disconnect();
            throw new IllegalStateException("remote download request failed");
        }

        String contentType = StringUtils.defaultIfBlank(connection.getContentType(), MediaType.APPLICATION_OCTET_STREAM_VALUE);
        int contentLength = connection.getContentLength();
        if (!isProbablyPackageDownload(url, contentType, contentLength))
        {
            String nextUrl = extractRelayDownloadUrl(connection, url);
            connection.disconnect();
            if (StringUtils.isNotBlank(nextUrl) && !StringUtils.equals(nextUrl, url))
            {
                proxyRemoteDownload(nextUrl, response, depth + 1);
                return;
            }
            throw new IllegalStateException("remote url is not an app package");
        }
        response.reset();
        response.setStatus(HttpStatus.OK.value());
        response.setContentType(contentType);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"guoke-game.apk\"");
        if (contentLength > 0)
        {
            response.setContentLength(contentLength);
        }
        try (InputStream inputStream = connection.getInputStream())
        {
            byte[] buffer = new byte[8192];
            int length = inputStream.read(buffer);
            if (length <= 0 || looksLikeTextError(buffer, length))
            {
                throw new IllegalStateException("remote url returned a text error page");
            }
            response.getOutputStream().write(buffer, 0, length);
            while ((length = inputStream.read(buffer)) != -1)
            {
                response.getOutputStream().write(buffer, 0, length);
            }
            response.getOutputStream().flush();
        }
        finally
        {
            connection.disconnect();
        }
    }

    private String extractRelayDownloadUrl(HttpURLConnection connection, String pageUrl)
    {
        try (InputStream inputStream = connection.getInputStream();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
        {
            byte[] buffer = new byte[4096];
            int length;
            int total = 0;
            while ((length = inputStream.read(buffer)) != -1 && total < 256 * 1024)
            {
                outputStream.write(buffer, 0, length);
                total += length;
            }
            String html = new String(outputStream.toByteArray(), StandardCharsets.UTF_8);
            String direct = firstDownloadHref(html, "立即下载", "即将下载", "下载");
            if (StringUtils.isBlank(direct))
            {
                direct = firstPackageHref(html);
            }
            return absoluteUrl(pageUrl, direct);
        }
        catch (Exception ignored)
        {
            return "";
        }
    }

    private String firstDownloadHref(String html, String... labels)
    {
        Matcher matcher = Pattern.compile("<a[^>]+href=[\"']([^\"']+)[\"'][^>]*>([\\s\\S]*?)</a>", Pattern.CASE_INSENSITIVE).matcher(StringUtils.defaultString(html));
        while (matcher.find())
        {
            String href = StringUtils.trimToEmpty(matcher.group(1)).replace("&amp;", "&");
            String label = StringUtils.defaultString(matcher.group(2)).replaceAll("<[^>]+>", "");
            for (String keyword : labels)
            {
                if (StringUtils.contains(label, keyword))
                {
                    return href;
                }
            }
        }
        return "";
    }

    private String firstPackageHref(String html)
    {
        Matcher matcher = Pattern.compile("href=[\"']([^\"']+\\.(?:apk|xapk|apks|apkm)(?:\\?[^\"']*)?)[\"']", Pattern.CASE_INSENSITIVE).matcher(StringUtils.defaultString(html));
        return matcher.find() ? matcher.group(1).replace("&amp;", "&") : "";
    }

    private String absoluteUrl(String baseUrl, String value)
    {
        String raw = StringUtils.trimToEmpty(value);
        if (StringUtils.isBlank(raw))
        {
            return "";
        }
        try
        {
            if (StringUtils.startsWithIgnoreCase(raw, "http://") || StringUtils.startsWithIgnoreCase(raw, "https://"))
            {
                return raw;
            }
            URI base = URI.create(baseUrl);
            return base.resolve(raw).toString();
        }
        catch (Exception ignored)
        {
            return raw;
        }
    }

    private boolean isProbablyPackageDownload(String url, String contentType, int contentLength)
    {
        String normalizedType = StringUtils.defaultString(contentType).toLowerCase();
        if (normalizedType.contains("text/html")
            || normalizedType.contains("application/json")
            || normalizedType.contains("text/plain")
            || normalizedType.contains("xml"))
        {
            return false;
        }
        String normalizedUrl = StringUtils.defaultString(url).toLowerCase();
        int queryIndex = normalizedUrl.indexOf('?');
        if (queryIndex >= 0)
        {
            normalizedUrl = normalizedUrl.substring(0, queryIndex);
        }
        boolean packageUrl = normalizedUrl.endsWith(".apk")
            || normalizedUrl.endsWith(".xapk")
            || normalizedUrl.endsWith(".apks")
            || normalizedUrl.endsWith(".apkm");
        boolean packageType = normalizedType.contains("application/vnd.android.package-archive")
            || normalizedType.contains("application/octet-stream")
            || normalizedType.contains("binary/octet-stream");
        if (contentLength > 0 && contentLength < 256 * 1024 && !packageUrl)
        {
            return false;
        }
        return packageUrl || packageType;
    }

    private boolean looksLikeTextError(byte[] bytes, int length)
    {
        if (bytes == null || length <= 0)
        {
            return true;
        }
        int limit = Math.min(length, 64);
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < limit; i++)
        {
            byte value = bytes[i];
            if (value > 32)
            {
                builder.append((char) value);
            }
        }
        String prefix = builder.toString().toLowerCase();
        return prefix.startsWith("<!doctype")
            || prefix.startsWith("<html")
            || prefix.startsWith("{")
            || prefix.startsWith("[");
    }

    private RemoteImage fetchRemoteImage(String url) throws Exception
    {
        String targetUrl = StringUtils.trimToEmpty(url);
        if (StringUtils.isBlank(targetUrl))
        {
            throw new IllegalArgumentException("empty url");
        }
        URI uri = URI.create(targetUrl);
        String host = StringUtils.defaultString(uri.getHost()).toLowerCase();
        if (!isAllowedImageHost(host))
        {
            throw new IllegalArgumentException("unsupported image host");
        }

        HttpURLConnection connection = (HttpURLConnection) new URL(targetUrl).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(6000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("User-Agent", "Mozilla/5.0 GuoKeGAME App");
        connection.setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8");
        connection.setRequestProperty("Referer", imageReferer(host));
        int status = connection.getResponseCode();
        if (status >= 400)
        {
            connection.disconnect();
            throw new IllegalStateException("image request failed");
        }

        byte[] bytes;
        String contentType = connection.getContentType();
        try (InputStream inputStream = connection.getInputStream();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
        {
            byte[] buffer = new byte[8192];
            int length;
            while ((length = inputStream.read(buffer)) != -1)
            {
                outputStream.write(buffer, 0, length);
            }
            bytes = outputStream.toByteArray();
        }
        finally
        {
            connection.disconnect();
        }

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (StringUtils.isNotBlank(contentType))
        {
            try
            {
                mediaType = MediaType.parseMediaType(contentType);
            }
            catch (Exception ignored)
            {
            }
        }
        return new RemoteImage(mediaType, bytes);
    }

    private boolean isAllowedImageHost(String host)
    {
        return host.endsWith("pic.87g.com")
            || host.endsWith("87g.com")
            || host.endsWith("doyo.cn")
            || host.endsWith("simg.doyo.cn")
            || host.endsWith("s1.doyo.cn")
            || host.endsWith("www.doyo.cn")
            || host.endsWith("img.wankr.com.cn")
            || host.endsWith("wankr.com.cn")
            || host.endsWith("img.wankr.com")
            || host.endsWith("ghxi.com")
            || host.endsWith("lovestu.com")
            || host.endsWith("ghpym.com");
    }

    private String imageReferer(String host)
    {
        if (host.endsWith("87g.com"))
        {
            return "https://www.87g.com/";
        }
        if (host.endsWith("doyo.cn"))
        {
            return "https://www.doyo.cn/";
        }
        if (host.endsWith("elionhu.com"))
        {
            return "https://www.doyo.cn/";
        }
        if (host.endsWith("wankr.com.cn") || host.endsWith("wankr.com"))
        {
            return "https://www.wankr.com.cn/";
        }
        if (host.endsWith("ghxi.com") || host.endsWith("lovestu.com") || host.endsWith("ghpym.com"))
        {
            return "https://www.ghxi.com/";
        }
        return "https://guokeyx.com/";
    }

    private static class RemoteImage
    {
        private final MediaType mediaType;
        private final byte[] bytes;

        private RemoteImage(MediaType mediaType, byte[] bytes)
        {
            this.mediaType = mediaType;
            this.bytes = bytes;
        }
    }
}
