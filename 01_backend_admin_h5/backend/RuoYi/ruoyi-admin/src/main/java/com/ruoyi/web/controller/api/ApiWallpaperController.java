package com.ruoyi.web.controller.api;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.system.service.front.IGkFrontApiService;

@Anonymous
@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/api/wallpapers")
public class ApiWallpaperController extends ApiBaseController
{
    @Autowired
    private IGkFrontApiService gkFrontApiService;

    @GetMapping("/discovery/")
    public ResponseEntity<?> discovery()
    {
        return ResponseEntity.ok(gkFrontApiService.buildWallpaperDiscovery());
    }

    @GetMapping("/list/")
    public ResponseEntity<?> list(
        @RequestParam(value = "categoryId", required = false) Long categoryId,
        @RequestParam(value = "page", required = false) Integer page,
        @RequestParam(value = "limit", required = false) Integer limit)
    {
        return ResponseEntity.ok(gkFrontApiService.buildWallpaperList(categoryId, page, limit));
    }

    @GetMapping("/download/")
    public ResponseEntity<?> download(
        @RequestParam(value = "url", required = false) String url,
        @RequestParam(value = "name", required = false) String name)
    {
        try
        {
            WallpaperImage image = fetchWallpaperImage(url);
            String safeName = (name == null ? "" : name.trim()).replaceAll("[\\\\/:*?\"<>|]+", "");
            if (safeName.isEmpty())
            {
                safeName = "wallpaper";
            }
            String path = image.uri.getPath() == null ? "" : image.uri.getPath().toLowerCase();
            String extension = path.endsWith(".png") ? ".png" : (path.endsWith(".webp") ? ".webp" : ".jpg");
            String filename = safeName + extension;
            return ResponseEntity.ok()
                .contentType(image.mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8.name()).replace("+", "%20"))
                .body(image.bytes);
        }
        catch (Exception ex)
        {
            return ResponseEntity.badRequest().body("image download failed");
        }
    }

    @GetMapping("/proxy/")
    public ResponseEntity<?> proxy(@RequestParam(value = "url", required = false) String url)
    {
        try
        {
            WallpaperImage image = fetchWallpaperImage(url);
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

    private WallpaperImage fetchWallpaperImage(String url) throws Exception
    {
        String targetUrl = url == null ? "" : url.trim();
        if (targetUrl.isEmpty())
        {
            throw new IllegalArgumentException("empty url");
        }
        URI uri = URI.create(targetUrl);
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
        if (!(host.endsWith("img.alicdn.com") || host.endsWith("guomantuku.com") || host.endsWith("mt123.cc")
            || host.endsWith("losi.cc")))
        {
            throw new IllegalArgumentException("unsupported image host");
        }

        HttpURLConnection connection = (HttpURLConnection) new URL(targetUrl).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(6000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("User-Agent", "Mozilla/5.0 GuoKeGAME Wallpaper");
        connection.setRequestProperty("Referer", host.endsWith("losi.cc") ? "https://m.losi.cc/"
            : (host.endsWith("mt123.cc") ? "https://mt123.cc/" : "https://guomantuku.com/"));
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
        if (contentType != null && !contentType.trim().isEmpty())
        {
            try
            {
                mediaType = MediaType.parseMediaType(contentType);
            }
            catch (Exception ignored)
            {
            }
        }
        return new WallpaperImage(uri, mediaType, bytes);
    }

    private static class WallpaperImage
    {
        private final URI uri;
        private final MediaType mediaType;
        private final byte[] bytes;

        private WallpaperImage(URI uri, MediaType mediaType, byte[] bytes)
        {
            this.uri = uri;
            this.mediaType = mediaType;
            this.bytes = bytes;
        }
    }
}
