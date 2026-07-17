package com.ruoyi.web.controller.api;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.service.front.IGkFrontAuthService;

@Anonymous
@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/api/auth")
public class ApiAuthController extends ApiBaseController
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Autowired
    private IGkFrontAuthService gkFrontAuthServiceImpl;

    @PostMapping("/login/")
    public ResponseEntity<?> login(@RequestBody Map<String, Object> payload, HttpServletRequest request)
    {
        try
        {
            return ResponseEntity.ok(gkFrontAuthServiceImpl.login(stringValue(payload, "account"), stringValue(payload, "password"), request));
        }
        catch (ServiceException ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @PostMapping("/register/")
    public ResponseEntity<?> register(@RequestBody Map<String, Object> payload, HttpServletRequest request)
    {
        try
        {
            return ResponseEntity.ok(gkFrontAuthServiceImpl.register(
                stringValue(payload, "username"),
                stringValue(payload, "password"),
                stringValue(payload, "confirm_password"),
                request));
        }
        catch (ServiceException ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @GetMapping("/me/")
    public ResponseEntity<?> me(HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontAuthServiceImpl.buildCurrentUserPayload(user.getUserId()));
    }

    @GetMapping("/security/")
    public ResponseEntity<?> security(HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontAuthServiceImpl.buildSecurityPayload(user.getUserId()));
    }

    @GetMapping("/privacy/")
    public ResponseEntity<?> privacy(HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontAuthServiceImpl.buildPrivacySettings(user.getUserId()));
    }

    @PatchMapping("/me/")
    public ResponseEntity<?> updateProfile(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        try
        {
            return ResponseEntity.ok(gkFrontAuthServiceImpl.updateProfile(user.getUserId(), mergeProfilePayload(payload, request)));
        }
        catch (ServiceException ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @PostMapping("/me/update/")
    public ResponseEntity<?> updateProfilePost(
        @RequestBody(required = false) String rawBody,
        @RequestParam Map<String, String> formParams,
        HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        try
        {
            Map<String, Object> payload = mergeFlexibleProfilePayload(rawBody, formParams, request);
            return ResponseEntity.ok(gkFrontAuthServiceImpl.updateProfile(user.getUserId(), payload));
        }
        catch (ServiceException ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @PostMapping("/privacy/")
    public ResponseEntity<?> updatePrivacy(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        try
        {
            return ResponseEntity.ok(gkFrontAuthServiceImpl.updatePrivacySettings(user.getUserId(), payload));
        }
        catch (ServiceException ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @PostMapping("/logout/")
    public ResponseEntity<?> logout(HttpServletRequest request)
    {
        return ResponseEntity.ok(gkFrontAuthServiceImpl.logout(request.getHeader("Authorization")));
    }

    @PostMapping("/avatar/")
    public ResponseEntity<?> uploadAvatar(@RequestParam(value = "file", required = false) MultipartFile file,
        @RequestParam(value = "avatar", required = false) MultipartFile avatar,
        HttpServletRequest request) throws Exception
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        try
        {
            MultipartFile target = file != null ? file : avatar;
            return ResponseEntity.ok(gkFrontAuthServiceImpl.uploadAvatar(user.getUserId(), target));
        }
        catch (ServiceException ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @PostMapping("/password/")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, Object> payload, HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        try
        {
            return ResponseEntity.ok(gkFrontAuthServiceImpl.changePassword(
                user.getUserId(),
                stringValue(payload, "current_password"),
                stringValue(payload, "new_password"),
                stringValue(payload, "confirm_password")));
        }
        catch (ServiceException ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @PostMapping("/account-delete/")
    public ResponseEntity<?> deleteAccount(HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        try
        {
            return ResponseEntity.ok(gkFrontAuthServiceImpl.deleteAccount(user.getUserId()));
        }
        catch (ServiceException ex)
        {
            return badRequest(ex.getMessage());
        }
    }

    @GetMapping("/avatar-file/")
    public ResponseEntity<?> avatarFile(@RequestParam("path") String path)
    {
        try
        {
            String decodedPath = URLDecoder.decode(path, StandardCharsets.UTF_8.name());
            String resourcePrefix = Constants.RESOURCE_PREFIX + "/";
            if (!decodedPath.startsWith(resourcePrefix))
            {
                return ResponseEntity.notFound().build();
            }

            Path basePath = Paths.get(RuoYiConfig.getProfile()).toAbsolutePath().normalize();
            String relativePath = decodedPath.substring(resourcePrefix.length());
            Path targetPath = basePath.resolve(relativePath).normalize();
            if (!targetPath.startsWith(basePath) || !Files.exists(targetPath) || Files.isDirectory(targetPath))
            {
                return ResponseEntity.notFound().build();
            }

            UrlResource resource = new UrlResource(targetPath.toUri());
            MediaType mediaType = MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM);
            return ResponseEntity.ok()
                .contentType(mediaType)
                .body(resource);
        }
        catch (Exception ex)
        {
            return ResponseEntity.notFound().build();
        }
    }

    private String stringValue(Map<String, Object> payload, String key)
    {
        return payload == null ? null : String.valueOf(payload.getOrDefault(key, ""));
    }

    private Map<String, Object> parseJsonPayload(HttpServletRequest request)
    {
        String payloadText = "";
        try
        {
            payloadText = request.getReader().lines().collect(Collectors.joining(System.lineSeparator()));
        }
        catch (Exception ex)
        {
            throw new ServiceException("Invalid JSON payload.");
        }
        if (payloadText == null || payloadText.trim().isEmpty())
        {
            return Collections.emptyMap();
        }
        try
        {
            return OBJECT_MAPPER.readValue(payloadText, new TypeReference<Map<String, Object>>() {});
        }
        catch (Exception ex)
        {
            throw new ServiceException("Invalid JSON payload.");
        }
    }

    private Map<String, Object> parseProfilePayload(HttpServletRequest request)
    {
        Map<String, Object> payload = parseJsonPayload(request);
        if (payload != null && !payload.isEmpty())
        {
            return payload;
        }

        Map<String, Object> fallback = new java.util.LinkedHashMap<String, Object>();
        copyRequestParam(request, fallback, "display_name");
        copyRequestParam(request, fallback, "bio");
        copyRequestParam(request, fallback, "gender");
        copyRequestParam(request, fallback, "birthday");
        copyRequestParam(request, fallback, "avatar_url");
        return fallback;
    }

    private Map<String, Object> mergeProfilePayload(Map<String, Object> payload, HttpServletRequest request)
    {
        if (payload != null && !payload.isEmpty())
        {
            return payload;
        }
        return parseProfilePayload(request);
    }

    private void copyRequestParam(HttpServletRequest request, Map<String, Object> target, String key)
    {
        String value = request.getParameter(key);
        if (value != null)
        {
            target.put(key, value);
        }
    }

    private void copyPayloadValue(Map<String, Object> target, String key, String value)
    {
        if (value != null)
        {
            target.put(key, value);
        }
    }

    private Map<String, Object> mergeFlexibleProfilePayload(String rawBody, Map<String, String> formParams, HttpServletRequest request)
    {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        mergePayloadValues(payload, formParams);
        copyRequestParam(request, payload, "display_name");
        copyRequestParam(request, payload, "bio");
        copyRequestParam(request, payload, "gender");
        copyRequestParam(request, payload, "birthday");
        copyRequestParam(request, payload, "avatar_url");
        mergePayloadValues(payload, parseRawProfilePayload(rawBody));
        return payload;
    }

    private void mergePayloadValues(Map<String, Object> target, Map<?, ?> source)
    {
        if (source == null || source.isEmpty())
        {
            return;
        }
        for (Map.Entry<?, ?> entry : source.entrySet())
        {
            if (entry.getKey() == null || entry.getValue() == null)
            {
                continue;
            }
            target.put(String.valueOf(entry.getKey()), entry.getValue());
        }
    }

    private Map<String, Object> parseRawProfilePayload(String rawBody)
    {
        if (rawBody == null || rawBody.trim().isEmpty())
        {
            return Collections.emptyMap();
        }
        String trimmed = rawBody.trim();
        if (trimmed.startsWith("{"))
        {
            try
            {
                return OBJECT_MAPPER.readValue(trimmed, new TypeReference<Map<String, Object>>() {});
            }
            catch (Exception ex)
            {
                throw new ServiceException("Invalid JSON payload.");
            }
        }
        return parseFormEncodedPayload(trimmed);
    }

    private Map<String, Object> parseFormEncodedPayload(String rawBody)
    {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        try
        {
            String[] pairs = rawBody.split("&");
            for (String pair : pairs)
            {
                if (pair == null || pair.isEmpty())
                {
                    continue;
                }
                int separatorIndex = pair.indexOf('=');
                String rawKey = separatorIndex >= 0 ? pair.substring(0, separatorIndex) : pair;
                String rawValue = separatorIndex >= 0 ? pair.substring(separatorIndex + 1) : "";
                String key = URLDecoder.decode(rawKey, StandardCharsets.UTF_8.name());
                String value = URLDecoder.decode(rawValue, StandardCharsets.UTF_8.name());
                payload.put(key, value);
            }
            return payload;
        }
        catch (Exception ex)
        {
            throw new ServiceException("Invalid form payload.");
        }
    }
}
