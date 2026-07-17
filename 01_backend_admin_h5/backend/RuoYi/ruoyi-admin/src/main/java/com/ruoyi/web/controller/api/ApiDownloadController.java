package com.ruoyi.web.controller.api;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.system.service.IGkOnlineDownloadService;

@Anonymous
@RestController
@RequestMapping("/api/download")
public class ApiDownloadController
{
    private static final String SHELL_PACKAGE_CLASSPATH =
        "static/tools/quark-login-shell/GuokeQuarkLoginShell-win-x64.zip";

    @Autowired
    private IGkOnlineDownloadService onlineDownloadService;

    @GetMapping("/quark/shell-package/")
    public ResponseEntity<ByteArrayResource> downloadQuarkShellPackage() throws Exception
    {
        InputStream stream = Thread.currentThread().getContextClassLoader().getResourceAsStream(SHELL_PACKAGE_CLASSPATH);
        if (stream == null)
        {
            return ResponseEntity.notFound().build();
        }
        byte[] bytes = toByteArray(stream);
        ByteArrayResource resource = new ByteArrayResource(bytes);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=GuokeQuarkLoginShell-win-x64.zip")
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .contentLength(bytes.length)
            .body(resource);
    }

    @PostMapping(value = "/quark/capture/", produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    @ResponseBody
    public String captureQuarkCookie(
        @RequestParam(value = "token", required = false) String token,
        @RequestParam(value = "cookie", required = false) String cookie,
        @RequestParam(value = "userAgent", required = false) String userAgent,
        @RequestParam(value = "cookieBundles", required = false) String cookieBundles)
    {
        if (StringUtils.isBlank(token))
        {
            return renderResultPage("导入失败", "当前导入令牌无效，请回到后台重新生成后再试。", false);
        }
        if (StringUtils.isBlank(cookie))
        {
            return renderResultPage("导入失败", "当前页面没有读取到 Cookie，请先确认已经登录夸克网盘。", false);
        }
        boolean success = onlineDownloadService.importQuarkCookieByToken(token, cookie, userAgent, cookieBundles);
        if (!success)
        {
            return renderResultPage("导入失败", "导入令牌已过期或已使用，请回到后台重新生成后再试。", false);
        }
        return renderResultPage("导入成功", "夸克登录态已经同步到下载策略。现在可以回到后台继续测试解析。", true);
    }

    @PostMapping(value = "/quark/capture/json/", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, Object> captureQuarkCookieJson(
        @RequestParam(value = "token", required = false) String token,
        @RequestParam(value = "cookie", required = false) String cookie,
        @RequestParam(value = "userAgent", required = false) String userAgent,
        @RequestParam(value = "cookieBundles", required = false) String cookieBundles)
    {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        if (StringUtils.isBlank(token))
        {
            result.put("code", 1);
            result.put("msg", "Import token is invalid. Please regenerate it in admin.");
            return result;
        }
        if (StringUtils.isBlank(cookie))
        {
            result.put("code", 1);
            result.put("msg", "Quark cookie was not captured. Please login first.");
            return result;
        }
        boolean success = onlineDownloadService.importQuarkCookieByToken(token, cookie, userAgent, cookieBundles);
        if (!success)
        {
            result.put("code", 1);
            result.put("msg", "Import token expired or already used. Please reopen the shell from admin.");
            return result;
        }
        result.put("code", 0);
        result.put("msg", "Quark cookie synced to admin.");
        return result;
    }

    private String renderResultPage(String title, String message, boolean success)
    {
        String safeTitle = escapeHtml(title);
        String safeMessage = escapeHtml(message);
        String accent = success ? "#17b392" : "#ef6b73";
        return "<!DOCTYPE html><html lang=\"zh\"><head><meta charset=\"UTF-8\">"
            + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
            + "<title>" + safeTitle + "</title>"
            + "<style>"
            + "body{margin:0;font-family:'Microsoft YaHei',sans-serif;background:#f5fbfa;color:#1f2d3d;display:flex;align-items:center;justify-content:center;min-height:100vh;padding:24px;}"
            + ".card{width:min(460px,100%);background:#fff;border-radius:20px;padding:32px 28px;box-shadow:0 18px 48px rgba(31,45,61,.08);border:1px solid rgba(23,179,146,.12);}"
            + ".badge{display:inline-flex;align-items:center;justify-content:center;padding:8px 14px;border-radius:999px;background:rgba(23,179,146,.08);color:" + accent + ";font-size:13px;font-weight:600;}"
            + ".title{margin:18px 0 12px;font-size:28px;font-weight:700;color:#132227;}"
            + ".message{margin:0;font-size:15px;line-height:1.8;color:#5d6b77;}"
            + ".tip{margin-top:18px;font-size:13px;color:#92a0ab;}"
            + "</style></head><body><div class=\"card\">"
            + "<div class=\"badge\">" + safeTitle + "</div>"
            + "<h1 class=\"title\">" + safeTitle + "</h1>"
            + "<p class=\"message\">" + safeMessage + "</p>"
            + "<p class=\"tip\">这个页面可以直接关闭，然后回到果壳后台继续操作。</p>"
            + "</div></body></html>";
    }

    private String escapeHtml(String value)
    {
        return StringUtils.defaultString(value)
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
    }

    private byte[] toByteArray(InputStream stream) throws Exception
    {
        try (InputStream in = stream; ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1)
            {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }
}
