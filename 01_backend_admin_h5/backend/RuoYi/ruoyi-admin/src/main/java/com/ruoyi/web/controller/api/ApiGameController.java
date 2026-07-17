package com.ruoyi.web.controller.api;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.GkOnlineDownloadEntry;
import com.ruoyi.system.domain.GkOnlineDownloadResult;
import com.ruoyi.system.service.IGkOnlineDownloadService;
import com.ruoyi.system.service.front.IGkFrontApiService;

@Anonymous
@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/api/games/catalog")
public class ApiGameController extends ApiBaseController
{
    private static final int DOWNLOAD_BUFFER_SIZE = 1024 * 1024;

    @Autowired
    private IGkFrontApiService gkFrontApiService;

    @Autowired
    private IGkOnlineDownloadService onlineDownloadService;

    @GetMapping("/{gameId}/detail/")
    public ResponseEntity<?> detail(@PathVariable("gameId") Long gameId, HttpServletRequest request)
    {
        try
        {
            SysUser user = getCurrentUser(request);
            return ResponseEntity.ok(gkFrontApiService.buildGameDetail(gameId, user == null ? null : user.getUserId()));
        }
        catch (ServiceException ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @PostMapping("/{gameId}/transfer/")
    public ResponseEntity<?> transfer(@PathVariable("gameId") Long gameId)
    {
        try
        {
            return ResponseEntity.ok(gkFrontApiService.recordGameTransfer(gameId));
        }
        catch (ServiceException ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @GetMapping("/{gameId}/download-meta/")
    public ResponseEntity<?> downloadMeta(@PathVariable("gameId") Long gameId)
    {
        try
        {
            Map<String, Object> detail = resolveGameDetail(gameId);
            String downloadUrl = stringValue(detail.get("download_url"));
            String title = stringValue(detail.get("title"));
            String provider = stringValue(detail.get("download_provider"));

            Map<String, Object> body = new LinkedHashMap<String, Object>();
            body.put("title", title);
            body.put("provider", provider);
            body.put("download_url", downloadUrl);
            body.put("available", StringUtils.isNotBlank(downloadUrl));
            body.put("code", StringUtils.isNotBlank(downloadUrl) ? "EXTERNAL_NETDISK_LINK" : "NO_NETDISK_LINK");
            body.put("detail", StringUtils.isNotBlank(downloadUrl)
                ? "Open the netdisk link in the external browser."
                : "No netdisk link is available.");
            return ResponseEntity.ok(body);
        }
        catch (ServiceException ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @GetMapping("/{gameId}/download/")
    public void download(@PathVariable("gameId") Long gameId, HttpServletResponse response)
    {
        try
        {
            Map<String, Object> detail = resolveGameDetail(gameId);
            String downloadUrl = stringValue(detail.get("download_url"));
            String title = stringValue(detail.get("title"));
            GkOnlineDownloadResult downloadResult = onlineDownloadService.prepareDownload(downloadUrl);
            if (downloadResult.isPackageDownload()
                && (downloadResult.getPackageEntries() == null || downloadResult.getPackageEntries().isEmpty()))
            {
                downloadResult = onlineDownloadService.prepareQuarkPackageDownload(downloadUrl);
            }

            if (downloadResult.isPackageDownload() && downloadResult.getPackageEntries() != null && !downloadResult.getPackageEntries().isEmpty())
            {
                writePackageDownload(response, downloadResult, title);
                return;
            }

            if (!downloadResult.isAvailable() || StringUtils.isBlank(downloadResult.getDirectUrl()))
            {
                writeDownloadError(response, HttpStatus.CONFLICT, downloadResult.getCode(), downloadResult.getDetail());
                return;
            }

            HttpURLConnection connection = (HttpURLConnection) new URL(downloadResult.getDirectUrl()).openConnection();
            connection.setInstanceFollowRedirects(true);
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(30000);
            applyDownloadHeaders(connection, downloadResult.getDownloadHeaders());
            if (StringUtils.isBlank(connection.getRequestProperty("User-Agent")))
            {
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 GuoKeGAME Online Download");
            }
            if (StringUtils.isBlank(connection.getRequestProperty("Accept")))
            {
                connection.setRequestProperty("Accept", "*/*");
            }

            int status = connection.getResponseCode();
            if (status >= 400)
            {
                String errorPreview = readTextPreview(connection.getErrorStream());
                connection.disconnect();
                writeDownloadError(response, HttpStatus.BAD_GATEWAY, "REMOTE_DOWNLOAD_FAILED",
                    StringUtils.defaultIfBlank(errorPreview, "远程资源暂时不可下载，请稍后重试。"));
                return;
            }

            String contentType = StringUtils.defaultString(connection.getContentType()).toLowerCase();
            if (looksLikeNonFileResponse(contentType))
            {
                String errorPreview = readTextPreview(connection.getInputStream());
                connection.disconnect();
                writeDownloadError(response, HttpStatus.CONFLICT, "REMOTE_DOWNLOAD_INVALID",
                    StringUtils.defaultIfBlank(errorPreview, "在线下载暂时还没拿到真实文件流，请稍后重试或使用转存。"));
                return;
            }

            final InputStream inputStream = new FilterInputStream(connection.getInputStream())
            {
                @Override
                public void close() throws IOException
                {
                    try
                    {
                        super.close();
                    }
                    finally
                    {
                        connection.disconnect();
                    }
                }
            };

            final long contentLength = connection.getContentLengthLong();
            final String remoteDisposition = connection.getHeaderField(HttpHeaders.CONTENT_DISPOSITION);
            final String filename = buildDownloadFilename(title, downloadResult.getDirectUrl(), contentType, remoteDisposition);
            MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
            try
            {
                if (StringUtils.isNotBlank(contentType))
                {
                    mediaType = MediaType.parseMediaType(contentType);
                }
            }
            catch (Exception ignored)
            {
            }

            response.reset();
            response.setStatus(HttpStatus.OK.value());
            response.setBufferSize(DOWNLOAD_BUFFER_SIZE);
            response.setContentType(mediaType.toString());
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8.name()).replace("+", "%20"));
            if (contentLength > 0)
            {
                response.setContentLengthLong(contentLength);
            }

            byte[] buffer = new byte[DOWNLOAD_BUFFER_SIZE];
            try (InputStream stream = new BufferedInputStream(inputStream, DOWNLOAD_BUFFER_SIZE))
            {
                int read;
                while ((read = stream.read(buffer)) != -1)
                {
                    response.getOutputStream().write(buffer, 0, read);
                }
            }
            response.flushBuffer();
        }
        catch (ServiceException ex)
        {
            writeDownloadError(response, HttpStatus.BAD_REQUEST, "GAME_NOT_FOUND", ex.getMessage());
        }
        catch (Exception ex)
        {
            writeDownloadError(response, HttpStatus.BAD_GATEWAY, "REMOTE_DOWNLOAD_FAILED", "远程资源暂时不可下载，请稍后重试。");
        }
    }

    private void writePackageDownload(HttpServletResponse response, GkOnlineDownloadResult downloadResult, String title) throws Exception
    {
        final List<GkOnlineDownloadEntry> entries = downloadResult.getPackageEntries();
        final Map<String, String> headers = downloadResult.getDownloadHeaders();
        final String filename = sanitizeFilename(StringUtils.defaultIfBlank(downloadResult.getPackageName(), title));

        response.reset();
        response.setStatus(HttpStatus.OK.value());
        response.setBufferSize(DOWNLOAD_BUFFER_SIZE);
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename*=UTF-8''" + URLEncoder.encode(filename + ".zip", StandardCharsets.UTF_8.name()).replace("+", "%20"));

        byte[] buffer = new byte[DOWNLOAD_BUFFER_SIZE];
        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(response.getOutputStream(), DOWNLOAD_BUFFER_SIZE), StandardCharsets.UTF_8))
        {
            zip.setLevel(Deflater.NO_COMPRESSION);
            for (GkOnlineDownloadEntry entry : entries)
            {
                downloadPackageEntry(zip, entry, headers, buffer);
            }
            zip.finish();
        }
        response.flushBuffer();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> resolveGameDetail(Long gameId)
    {
        Map<String, Object> payload = gkFrontApiService.buildGameDetail(gameId, null);
        Object game = payload == null ? null : payload.get("game");
        if (!(game instanceof Map))
        {
            throw new ServiceException("Game not found.");
        }
        return (Map<String, Object>) game;
    }

    private void writeDownloadError(HttpServletResponse response, HttpStatus status, String code, String detail)
    {
        try
        {
            response.reset();
            response.setStatus(status.value());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            String json = "{\"code\":\""
                + escapeJson(StringUtils.defaultIfBlank(code, "DOWNLOAD_FAILED"))
                + "\",\"detail\":\""
                + escapeJson(StringUtils.defaultIfBlank(detail, "下载失败"))
                + "\"}";
            response.getWriter().write(json);
            response.flushBuffer();
        }
        catch (IOException ignored)
        {
        }
    }

    private String stringValue(Object value)
    {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private void applyDownloadHeaders(HttpURLConnection connection, Map<String, String> headers)
    {
        if (connection == null || headers == null || headers.isEmpty())
        {
            return;
        }
        for (Map.Entry<String, String> entry : headers.entrySet())
        {
            String headerName = StringUtils.trimToEmpty(entry.getKey());
            String headerValue = StringUtils.trimToEmpty(entry.getValue());
            if (StringUtils.isBlank(headerName) || StringUtils.isBlank(headerValue))
            {
                continue;
            }
            String lowerName = headerName.toLowerCase();
            if ("host".equals(lowerName)
                || "content-length".equals(lowerName)
                || "transfer-encoding".equals(lowerName)
                || "connection".equals(lowerName))
            {
                continue;
            }
            connection.setRequestProperty(headerName, headerValue);
        }
    }

    private boolean looksLikeNonFileResponse(String contentType)
    {
        String normalized = StringUtils.defaultString(contentType).toLowerCase();
        return normalized.contains("text/html")
            || normalized.contains("application/json")
            || normalized.contains("text/plain");
    }

    private String readTextPreview(InputStream stream)
    {
        if (stream == null)
        {
            return "";
        }
        try (InputStream input = stream)
        {
            byte[] buffer = new byte[2048];
            int length = input.read(buffer);
            if (length <= 0)
            {
                return "";
            }
            String body = new String(buffer, 0, length, StandardCharsets.UTF_8).trim();
            if (StringUtils.isBlank(body))
            {
                return "";
            }
            if (body.startsWith("{") || body.startsWith("["))
            {
                return "远程资源返回的是状态数据，还没有拿到真实文件流。";
            }
            return body.length() > 120 ? body.substring(0, 120) : body;
        }
        catch (Exception ignored)
        {
            return "";
        }
    }

    private String buildDownloadFilename(String title, String url, String contentType, String remoteDisposition)
    {
        String remoteFilename = extractFilenameFromDisposition(remoteDisposition);
        if (StringUtils.isNotBlank(remoteFilename))
        {
            return remoteFilename;
        }
        String safeName = StringUtils.defaultIfBlank(title, "game-download").replaceAll("[\\\\/:*?\"<>|]+", "");
        if (StringUtils.isBlank(safeName))
        {
            safeName = "game-download";
        }
        String lowerUrl = StringUtils.defaultString(url).toLowerCase();
        if (lowerUrl.matches(".*\\.(zip|rar|7z|exe|apk|iso|pkg|tar|gz|bz2|xz)(\\?.*)?$"))
        {
            int dotIndex = lowerUrl.lastIndexOf('.');
            int queryIndex = lowerUrl.indexOf('?', dotIndex);
            String extension = queryIndex > dotIndex ? lowerUrl.substring(dotIndex, queryIndex) : lowerUrl.substring(dotIndex);
            return safeName + extension;
        }
        if (StringUtils.defaultString(contentType).toLowerCase().contains("application/vnd.android.package-archive"))
        {
            return safeName + ".apk";
        }
        if (StringUtils.defaultString(contentType).toLowerCase().contains("application/zip"))
        {
            return safeName + ".zip";
        }
        if (StringUtils.defaultString(contentType).toLowerCase().contains("application/x-7z-compressed"))
        {
            return safeName + ".7z";
        }
        if (StringUtils.defaultString(contentType).toLowerCase().contains("application/x-rar-compressed"))
        {
            return safeName + ".rar";
        }
        return safeName + ".bin";
    }

    private String extractFilenameFromDisposition(String contentDisposition)
    {
        String disposition = StringUtils.defaultString(contentDisposition);
        if (StringUtils.isBlank(disposition))
        {
            return "";
        }
        String encodedToken = "filename*=";
        int encodedIndex = disposition.toLowerCase().indexOf(encodedToken);
        if (encodedIndex >= 0)
        {
            String encodedPart = disposition.substring(encodedIndex + encodedToken.length()).trim();
            int charsetSplit = encodedPart.indexOf("''");
            if (charsetSplit >= 0)
            {
                encodedPart = encodedPart.substring(charsetSplit + 2);
            }
            encodedPart = encodedPart.replace("\"", "").trim();
            try
            {
                return sanitizeFilename(URLDecoder.decode(encodedPart, StandardCharsets.UTF_8.name()));
            }
            catch (Exception ignored)
            {
                return sanitizeFilename(encodedPart);
            }
        }
        String plainToken = "filename=";
        int plainIndex = disposition.toLowerCase().indexOf(plainToken);
        if (plainIndex >= 0)
        {
            String plainPart = disposition.substring(plainIndex + plainToken.length()).trim();
            int semicolonIndex = plainPart.indexOf(';');
            if (semicolonIndex >= 0)
            {
                plainPart = plainPart.substring(0, semicolonIndex);
            }
            return sanitizeFilename(plainPart.replace("\"", "").trim());
        }
        return "";
    }

    private String sanitizeFilename(String value)
    {
        return StringUtils.defaultString(value).replaceAll("[\\\\/:*?\"<>|]+", "").trim();
    }

    private String escapeJson(String value)
    {
        return StringUtils.defaultString(value)
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\r", "\\r")
            .replace("\n", "\\n");
    }

    private void downloadPackageEntry(ZipOutputStream zip,
                                      GkOnlineDownloadEntry entry,
                                      Map<String, String> headers,
                                      byte[] buffer) throws IOException
    {
        try
        {
            HttpURLConnection connection = (HttpURLConnection) new URL(entry.getDirectUrl()).openConnection();
            connection.setInstanceFollowRedirects(true);
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(30000);
            applyDownloadHeaders(connection, headers);
            if (StringUtils.isBlank(connection.getRequestProperty("User-Agent")))
            {
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 GuoKeGAME Online Download");
            }
            if (StringUtils.isBlank(connection.getRequestProperty("Accept")))
            {
                connection.setRequestProperty("Accept", "*/*");
            }
            int status = connection.getResponseCode();
            if (status >= 400)
            {
                String errorPreview = readTextPreview(connection.getErrorStream());
                connection.disconnect();
                throw new IOException(StringUtils.defaultIfBlank(errorPreview, "remote package file download failed"));
            }
            String contentType = StringUtils.defaultString(connection.getContentType()).toLowerCase();
            if (looksLikeNonFileResponse(contentType))
            {
                String errorPreview = readTextPreview(connection.getInputStream());
                connection.disconnect();
                throw new IOException(StringUtils.defaultIfBlank(errorPreview, "remote package file is not a file stream"));
            }
            String entryName = sanitizeZipEntryName(entry.getRelativePath(), entry.getFileName());
            ZipEntry zipEntry = new ZipEntry(entryName);
            if (entry.getSize() > 0)
            {
                zipEntry.setSize(entry.getSize());
            }
            zip.putNextEntry(zipEntry);
            try (InputStream input = new BufferedInputStream(connection.getInputStream(), DOWNLOAD_BUFFER_SIZE))
            {
                int read;
                int chunkBytes = 0;
                while ((read = input.read(buffer)) != -1)
                {
                    zip.write(buffer, 0, read);
                    chunkBytes += read;
                    if (chunkBytes >= DOWNLOAD_BUFFER_SIZE * 4)
                    {
                        zip.flush();
                        chunkBytes = 0;
                    }
                }
            }
            finally
            {
                zip.closeEntry();
                connection.disconnect();
            }
        }
        catch (IOException ex)
        {
            throw ex;
        }
        catch (Exception ex)
        {
            throw new IOException("package stream failed", ex);
        }
    }

    private String sanitizeZipEntryName(String relativePath, String fallbackName)
    {
        String path = StringUtils.defaultIfBlank(relativePath, fallbackName).replace("\\", "/");
        String[] parts = path.split("/");
        StringBuilder builder = new StringBuilder();
        for (String part : parts)
        {
            String clean = sanitizeFilename(part);
            if (StringUtils.isBlank(clean))
            {
                continue;
            }
            if (builder.length() > 0)
            {
                builder.append('/');
            }
            builder.append(clean);
        }
        String result = builder.toString();
        return StringUtils.isBlank(result) ? sanitizeFilename(StringUtils.defaultIfBlank(fallbackName, "file.bin")) : result;
    }
}
