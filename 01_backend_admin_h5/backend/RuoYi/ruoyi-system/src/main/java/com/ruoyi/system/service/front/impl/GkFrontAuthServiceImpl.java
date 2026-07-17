package com.ruoyi.system.service.front.impl;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import org.apache.shiro.crypto.hash.Md5Hash;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.config.ServerConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.IpUtils;
import com.ruoyi.common.utils.ShiroUtils;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.common.utils.uuid.IdUtils;
import com.ruoyi.system.domain.GkApiToken;
import com.ruoyi.system.domain.GkUserProfile;
import com.ruoyi.system.mapper.GkApiTokenMapper;
import com.ruoyi.system.mapper.GkUserProfileMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.front.IGkFrontAuthService;

@Service
public class GkFrontAuthServiceImpl implements IGkFrontAuthService
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final int TOKEN_EXPIRE_DAYS = 30;
    private static final String TOKEN_PREFIX = "gk_";

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private GkUserProfileMapper gkUserProfileMapper;

    @Autowired
    private GkApiTokenMapper gkApiTokenMapper;

    @Autowired
    private ServerConfig serverConfig;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> login(String account, String password, HttpServletRequest request)
    {
        if (StringUtils.isBlank(account) || StringUtils.isBlank(password))
        {
            throw new ServiceException("Account and password are required.");
        }

        gkApiTokenMapper.deleteExpiredTokens();

        SysUser user = findUserByAccount(account.trim());
        if (user == null)
        {
            throw new ServiceException("Account not found.");
        }
        if (!"0".equals(user.getStatus()) || "2".equals(user.getDelFlag()))
        {
            throw new ServiceException("Current account is unavailable.");
        }

        if (!StringUtils.equals(user.getPassword(), encryptPassword(user.getLoginName(), password, user.getSalt())))
        {
            throw new ServiceException("Password is incorrect.");
        }
        ensureProfile(user);

        Date now = new Date();
        user.setLoginIp(IpUtils.getIpAddr(request));
        user.setLoginDate(now);
        sysUserMapper.updateLoginInfo(user.getUserId(), user.getLoginIp(), user.getLoginDate());

        GkUserProfile profile = loadProfile(user.getUserId());
        profile.setLastLoginIp(user.getLoginIp());
        profile.setLastLoginAt(now);
        profile.setUpdateBy(user.getLoginName());
        gkUserProfileMapper.updateUserProfile(profile);

        String tokenValue = TOKEN_PREFIX + IdUtils.fastSimpleUUID();
        GkApiToken token = new GkApiToken();
        token.setUserId(user.getUserId());
        token.setTokenValue(tokenValue);
        token.setStatus("0");
        token.setIpAddr(user.getLoginIp());
        token.setDeviceInfo(readUserAgent(request));
        token.setLastAccessAt(now);
        token.setExpireAt(new Date(now.getTime() + TOKEN_EXPIRE_DAYS * 24L * 60L * 60L * 1000L));
        gkApiTokenMapper.insertToken(token);

        Map<String, Object> result = new HashMap<String, Object>();
        result.put("token", tokenValue);
        result.put("user", buildUserPayload(user, profile));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> register(String username, String password, String confirmPassword, HttpServletRequest request)
    {
        if (StringUtils.isBlank(username) || StringUtils.isBlank(password))
        {
            throw new ServiceException("Username and password are required.");
        }
        if (!StringUtils.equals(password, confirmPassword))
        {
            throw new ServiceException("Passwords do not match.");
        }
        if (sysUserMapper.checkLoginNameUnique(username) != null)
        {
            throw new ServiceException("Username already exists.");
        }

        SysUser user = new SysUser();
        user.setLoginName(username.trim());
        user.setUserName(username.trim());
        user.setUserType("00");
        user.setStatus("0");
        user.setDelFlag("0");
        user.setCreateBy("front-api");
        user.setUpdateBy("front-api");
        user.setSalt(ShiroUtils.randomSalt());
        user.setPassword(encryptPassword(user.getLoginName(), password, user.getSalt()));
        user.setPwdUpdateDate(new Date());
        sysUserMapper.insertUser(user);

        GkUserProfile profile = new GkUserProfile();
        profile.setUserId(user.getUserId());
        profile.setUsername(user.getLoginName());
        profile.setNickname(user.getUserName());
        profile.setStatus("0");
        profile.setFavoritesCount(0);
        profile.setLibraryCount(0);
        profile.setNoticePrefJson("{}");
        profile.setPrivacyPrefJson("{}");
        profile.setCreateBy("front-api");
        profile.setUpdateBy("front-api");
        gkUserProfileMapper.insertUserProfile(profile);

        return login(username, password, request);
    }

    @Override
    public SysUser resolveUserByToken(String authorization, HttpServletRequest request)
    {
        String tokenValue = normalizeToken(authorization);
        if (StringUtils.isBlank(tokenValue))
        {
            return null;
        }

        gkApiTokenMapper.deleteExpiredTokens();
        GkApiToken token = gkApiTokenMapper.selectByTokenValue(tokenValue);
        if (token == null || !"0".equals(token.getStatus()))
        {
            return null;
        }
        if (token.getExpireAt() != null && token.getExpireAt().before(new Date()))
        {
            gkApiTokenMapper.deleteByTokenValue(tokenValue);
            return null;
        }

        SysUser user = sysUserMapper.selectUserById(token.getUserId());
        if (user == null || !"0".equals(user.getStatus()) || "2".equals(user.getDelFlag()))
        {
            return null;
        }

        gkApiTokenMapper.touchToken(token.getTokenId(), new Date(), IpUtils.getIpAddr(request), readUserAgent(request));
        ensureProfile(user);
        return user;
    }

    @Override
    public Map<String, Object> buildCurrentUserPayload(Long userId)
    {
        SysUser user = sysUserMapper.selectUserById(userId);
        if (user == null)
        {
            throw new ServiceException("User not found.");
        }
        GkUserProfile profile = ensureProfile(user);
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("user", buildUserPayload(user, profile));
        return result;
    }

    @Override
    public Map<String, Object> buildSecurityPayload(Long userId)
    {
        SysUser user = sysUserMapper.selectUserById(userId);
        if (user == null)
        {
            throw new ServiceException("User not found.");
        }
        GkUserProfile profile = ensureProfile(user);
        int score = 40;
        if (StringUtils.isNotBlank(user.getAvatar()) || StringUtils.isNotBlank(profile.getAvatarUrl()))
        {
            score += 15;
        }
        if (StringUtils.isNotBlank(user.getPhonenumber()) || StringUtils.isNotBlank(profile.getMobile()))
        {
            score += 20;
        }
        if (StringUtils.isNotBlank(user.getEmail()) || StringUtils.isNotBlank(profile.getEmail()))
        {
            score += 15;
        }
        if (user.getPwdUpdateDate() != null)
        {
            score += 10;
        }

        Map<String, Object> payload = new HashMap<String, Object>();
        payload.put("security_score", Math.min(score, 100));
        payload.put("username", user.getLoginName());
        payload.put("mobile", StringUtils.defaultIfBlank(profile.getMobile(), user.getPhonenumber()));
        payload.put("email", StringUtils.defaultIfBlank(profile.getEmail(), user.getEmail()));
        payload.put("verified", "0".equals(user.getStatus()));
        payload.put("last_login_at", profile.getLastLoginAt());
        payload.put("password_updated_at", user.getPwdUpdateDate());
        return payload;
    }

    @Override
    public Map<String, Object> buildPrivacySettings(Long userId)
    {
        SysUser user = sysUserMapper.selectUserById(userId);
        if (user == null)
        {
            throw new ServiceException("User not found.");
        }
        GkUserProfile profile = ensureProfile(user);
        Map<String, Object> settings = buildDefaultPrivacySettings();
        settings.putAll(parsePreferenceJson(profile.getPrivacyPrefJson()));

        Map<String, Object> result = new HashMap<String, Object>();
        result.put("settings", settings);
        result.put("updated_at", profile.getUpdateTime());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> updateProfile(Long userId, Map<String, Object> payload)
    {
        SysUser user = sysUserMapper.selectUserById(userId);
        if (user == null)
        {
            throw new ServiceException("User not found.");
        }

        GkUserProfile profile = ensureProfile(user);
        String displayName = readString(payload, "display_name");
        if (displayName != null)
        {
            user.setUserName(displayName);
            profile.setNickname(displayName);
        }
        String bio = readString(payload, "bio");
        if (bio != null)
        {
            profile.setBio(bio);
        }
        String gender = readString(payload, "gender");
        if (gender != null)
        {
            String sexCode = toSysUserSex(gender);
            profile.setGender(sexCode);
            user.setSex(sexCode);
        }
        String birthday = readString(payload, "birthday");
        if (birthday != null && birthday.length() >= 10)
        {
            profile.setBirthday(java.sql.Date.valueOf(birthday.substring(0, 10)));
        }
        String avatarUrl = readString(payload, "avatar_url");
        if (avatarUrl != null)
        {
            String storedAvatarUrl = extractStoredAvatarUrl(avatarUrl);
            profile.setAvatarUrl(storedAvatarUrl);
            user.setAvatar(storedAvatarUrl);
        }
        profile.setUpdateBy(user.getLoginName());
        user.setUpdateBy(user.getLoginName());
        sysUserMapper.updateFrontProfileCore(user.getUserId(), user.getUserName(), user.getSex(), user.getAvatar(), user.getLoginName());
        gkUserProfileMapper.updateProfileCoreFields(user.getUserId(), profile.getNickname(), profile.getBio(), profile.getGender(),
            profile.getBirthday(), profile.getAvatarUrl(), user.getLoginName());
        return buildCurrentUserPayload(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> updatePrivacySettings(Long userId, Map<String, Object> payload)
    {
        SysUser user = sysUserMapper.selectUserById(userId);
        if (user == null)
        {
            throw new ServiceException("User not found.");
        }

        GkUserProfile profile = ensureProfile(user);
        Map<String, Object> normalized = buildDefaultPrivacySettings();
        normalized.putAll(parsePreferenceJson(profile.getPrivacyPrefJson()));
        normalized.put("profile_visible", readBoolean(payload, "profile_visible", readBoolean(payload, "profileVisible", true)));
        normalized.put("stats_visible", readBoolean(payload, "stats_visible", readBoolean(payload, "statsVisible", true)));
        normalized.put("friend_recommendation", readBoolean(payload, "friend_recommendation", readBoolean(payload, "friendRecommendation", true)));

        profile.setPrivacyPrefJson(writePreferenceJson(normalized));
        profile.setUpdateBy(user.getLoginName());
        gkUserProfileMapper.updateUserProfile(profile);
        return buildPrivacySettings(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> uploadAvatar(Long userId, MultipartFile file) throws Exception
    {
        SysUser user = sysUserMapper.selectUserById(userId);
        if (user == null)
        {
            throw new ServiceException("User not found.");
        }
        if (file == null || file.isEmpty())
        {
            throw new ServiceException("Avatar file is required.");
        }

        String fileName = FileUploadUtils.upload(RuoYiConfig.getUploadPath(), file, MimeTypeUtils.IMAGE_EXTENSION, true);
        String avatarUrl = serverConfig.getUrl() + fileName;

        GkUserProfile profile = ensureProfile(user);
        profile.setAvatarUrl(avatarUrl);
        profile.setUpdateBy(user.getLoginName());
        gkUserProfileMapper.updateUserProfile(profile);

        user.setAvatar(avatarUrl);
        user.setUpdateBy(user.getLoginName());
        sysUserMapper.updateUser(user);

        Map<String, Object> result = new HashMap<String, Object>();
        result.put("avatar_url", normalizeAvatarUrl(avatarUrl));
        result.put("user", buildUserPayload(user, profile));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> changePassword(Long userId, String currentPassword, String newPassword, String confirmPassword)
    {
        SysUser user = sysUserMapper.selectUserById(userId);
        if (user == null)
        {
            throw new ServiceException("User not found.");
        }
        if (StringUtils.isBlank(currentPassword) || StringUtils.isBlank(newPassword))
        {
            throw new ServiceException("Current password and new password are required.");
        }
        if (!StringUtils.equals(newPassword, confirmPassword))
        {
            throw new ServiceException("Passwords do not match.");
        }
        if (!StringUtils.equals(user.getPassword(), encryptPassword(user.getLoginName(), currentPassword, user.getSalt())))
        {
            throw new ServiceException("Current password is incorrect.");
        }
        String newSalt = ShiroUtils.randomSalt();
        String encrypted = encryptPassword(user.getLoginName(), newPassword, newSalt);
        sysUserMapper.resetUserPwd(user.getUserId(), encrypted, newSalt);
        user.setSalt(newSalt);
        user.setPassword(encrypted);
        user.setPwdUpdateDate(new Date());
        user.setUpdateBy(user.getLoginName());
        sysUserMapper.updateUser(user);
        gkApiTokenMapper.deleteByUserId(userId);

        Map<String, Object> result = new HashMap<String, Object>();
        result.put("detail", "\u5bc6\u7801\u4fee\u6539\u6210\u529f\uff0c\u8bf7\u91cd\u65b0\u767b\u5f55\u3002");
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> deleteAccount(Long userId)
    {
        SysUser user = sysUserMapper.selectUserById(userId);
        if (user == null)
        {
            throw new ServiceException("User not found.");
        }

        GkUserProfile profile = ensureProfile(user);
        profile.setStatus("2");
        profile.setUpdateBy(user.getLoginName());
        gkUserProfileMapper.updateUserProfile(profile);
        sysUserMapper.softDeleteFrontAccount(userId, user.getLoginName());
        gkApiTokenMapper.deleteByUserId(userId);

        Map<String, Object> result = new HashMap<String, Object>();
        result.put("detail", "\u8d26\u53f7\u5df2\u6ce8\u9500\uff0c\u8bf7\u91cd\u65b0\u767b\u5f55\u3002");
        return result;
    }

    @Override
    public Map<String, Object> logout(String authorization)
    {
        String tokenValue = normalizeToken(authorization);
        if (StringUtils.isNotBlank(tokenValue))
        {
            gkApiTokenMapper.deleteByTokenValue(tokenValue);
        }
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("detail", "\u5df2\u9000\u51fa\u767b\u5f55");
        return result;
    }

    private SysUser findUserByAccount(String account)
    {
        SysUser user = sysUserMapper.selectUserByLoginName(account);
        if (user != null)
        {
            return user;
        }
        if (account.contains("@"))
        {
            return sysUserMapper.selectUserByEmail(account);
        }
        return null;
    }

    private String normalizeToken(String authorization)
    {
        if (StringUtils.isBlank(authorization))
        {
            return null;
        }
        String trimmed = authorization.trim();
        if (trimmed.regionMatches(true, 0, "Token ", 0, 6))
        {
            return trimmed.substring(6).trim();
        }
        return trimmed;
    }

    private String readUserAgent(HttpServletRequest request)
    {
        return request == null ? "" : StringUtils.defaultString(request.getHeader("User-Agent"));
    }

    private String encryptPassword(String loginName, String password, String salt)
    {
        return new Md5Hash(loginName + password + salt).toHex();
    }

    private String readString(Map<String, Object> payload, String key)
    {
        if (payload == null || !payload.containsKey(key))
        {
            return null;
        }
        Object value = payload.get(key);
        return value == null ? null : String.valueOf(value).trim();
    }

    private GkUserProfile ensureProfile(SysUser user)
    {
        GkUserProfile profile = loadProfile(user.getUserId());
        if (profile != null)
        {
            return profile;
        }

        profile = new GkUserProfile();
        profile.setUserId(user.getUserId());
        profile.setUsername(user.getLoginName());
        profile.setNickname(user.getUserName());
        profile.setAvatarUrl(user.getAvatar());
        profile.setEmail(user.getEmail());
        profile.setMobile(user.getPhonenumber());
        profile.setGender(StringUtils.defaultIfBlank(user.getSex(), "0"));
        profile.setStatus("0");
        profile.setFavoritesCount(0);
        profile.setLibraryCount(0);
        profile.setNoticePrefJson("{}");
        profile.setPrivacyPrefJson("{}");
        profile.setCreateBy("front-api");
        profile.setUpdateBy("front-api");
        gkUserProfileMapper.insertUserProfile(profile);
        return loadProfile(user.getUserId());
    }

    private GkUserProfile loadProfile(Long userId)
    {
        GkUserProfile query = new GkUserProfile();
        query.setUserId(userId);
        List<GkUserProfile> profiles = gkUserProfileMapper.selectUserProfileList(query);
        return profiles == null || profiles.isEmpty() ? null : profiles.get(0);
    }

    private Map<String, Object> buildUserPayload(SysUser user, GkUserProfile profile)
    {
        Map<String, Object> userData = new HashMap<String, Object>();
        userData.put("id", user.getUserId());
        userData.put("username", user.getLoginName());
        userData.put("email", user.getEmail());

        Map<String, Object> profileData = new HashMap<String, Object>();
        int libraryCount = profile.getLibraryCount() == null ? 0 : profile.getLibraryCount().intValue();
        int favoriteCount = profile.getFavoritesCount() == null ? 0 : profile.getFavoritesCount().intValue();
        profileData.put("display_name", StringUtils.defaultIfBlank(profile.getNickname(), user.getUserName()));
        profileData.put("avatar_url", normalizeAvatarUrl(StringUtils.defaultIfBlank(profile.getAvatarUrl(), user.getAvatar())));
        profileData.put("bio", StringUtils.defaultString(profile.getBio()));
        profileData.put("birthday", formatBirthday(profile.getBirthday()));
        profileData.put("gender", normalizeFrontendGender(StringUtils.defaultIfBlank(profile.getGender(), user.getSex())));
        profileData.put("badge_level", buildBadgeLevelText(libraryCount, favoriteCount));
        profileData.put("weekly_play_minutes", libraryCount * 18);
        profileData.put("achievement_points", libraryCount * 10 + favoriteCount * 5);
        profileData.put("installed_game_count", libraryCount);
        userData.put("profile", profileData);
        return userData;
    }

    private String buildBadgeLevel(int libraryCount, int favoriteCount)
    {
        int total = libraryCount + favoriteCount;
        if (total >= 30)
        {
            return "资深玩家";
        }
        if (total >= 15)
        {
            return "核心玩家";
        }
        if (total >= 5)
        {
            return "活跃玩家";
        }
        return "新手玩家";
    }
    private String buildBadgeLevelDisplay(int libraryCount, int favoriteCount)
    {
        int total = libraryCount + favoriteCount;
        if (total >= 30)
        {
            return "资深玩家";
        }
        if (total >= 15)
        {
            return "核心玩家";
        }
        if (total >= 5)
        {
            return "活跃玩家";
        }
        return "新手玩家";
    }

    private String normalizeFrontendGender(String rawValue)
    {
        String value = StringUtils.trimToEmpty(rawValue).toLowerCase();
        if ("0".equals(value) || "male".equals(value) || "man".equals(value) || "男".equals(value))
        {
            return "male";
        }
        if ("1".equals(value) || "female".equals(value) || "woman".equals(value) || "女".equals(value))
        {
            return "female";
        }
        return "unknown";
    }

    private String toSysUserSex(String rawValue)
    {
        String value = normalizeFrontendGender(rawValue);
        if ("male".equals(value))
        {
            return "0";
        }
        if ("female".equals(value))
        {
            return "1";
        }
        return "2";
    }

    private String buildBadgeLevelText(int libraryCount, int favoriteCount)
    {
        int total = libraryCount + favoriteCount;
        if (total >= 30)
        {
            return "\u8d44\u6df1\u73a9\u5bb6";
        }
        if (total >= 15)
        {
            return "\u6838\u5fc3\u73a9\u5bb6";
        }
        if (total >= 5)
        {
            return "\u6d3b\u8dc3\u73a9\u5bb6";
        }
        return "\u65b0\u624b\u73a9\u5bb6";
    }

    private String formatBirthday(Date birthday)
    {
        if (birthday == null)
        {
            return "";
        }
        return new java.text.SimpleDateFormat("yyyy-MM-dd").format(birthday);
    }

    private String normalizeAvatarUrl(String avatarUrl)
    {
        String value = StringUtils.trimToEmpty(avatarUrl);
        if (StringUtils.isBlank(value))
        {
            return "";
        }
        if (value.contains("/api/auth/avatar-file/"))
        {
            return value;
        }
        int resourceIndex = value.indexOf(Constants.RESOURCE_PREFIX + "/");
        if (resourceIndex < 0)
        {
            return value;
        }
        String profilePath = value.substring(resourceIndex);
        String encodedPath = encodeUtf8(profilePath);
        return serverConfig.getUrl() + "/api/auth/avatar-file/?path=" + encodedPath;
    }

    private String extractStoredAvatarUrl(String avatarUrl)
    {
        String value = StringUtils.trimToEmpty(avatarUrl);
        if (StringUtils.isBlank(value))
        {
            return value;
        }
        String marker = "/api/auth/avatar-file/?path=";
        int markerIndex = value.indexOf(marker);
        if (markerIndex < 0)
        {
            return value;
        }
        String encodedPath = value.substring(markerIndex + marker.length());
        return decodeUtf8(encodedPath);
    }

    private String encodeUtf8(String value)
    {
        try
        {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        }
        catch (Exception ex)
        {
            return value;
        }
    }

    private String decodeUtf8(String value)
    {
        try
        {
            return URLDecoder.decode(value, StandardCharsets.UTF_8.name());
        }
        catch (Exception ex)
        {
            return value;
        }
    }

    private Map<String, Object> buildDefaultPrivacySettings()
    {
        Map<String, Object> defaults = new HashMap<String, Object>();
        defaults.put("profile_visible", Boolean.TRUE);
        defaults.put("stats_visible", Boolean.FALSE);
        defaults.put("friend_recommendation", Boolean.TRUE);
        return defaults;
    }

    private Map<String, Object> parsePreferenceJson(String rawJson)
    {
        if (StringUtils.isBlank(rawJson))
        {
            return new HashMap<String, Object>();
        }
        try
        {
            return OBJECT_MAPPER.readValue(rawJson, new TypeReference<Map<String, Object>>() {});
        }
        catch (Exception ex)
        {
            return new HashMap<String, Object>();
        }
    }

    private String writePreferenceJson(Map<String, Object> payload)
    {
        try
        {
            return OBJECT_MAPPER.writeValueAsString(payload);
        }
        catch (Exception ex)
        {
            throw new ServiceException("Failed to save preference settings.");
        }
    }

    private boolean readBoolean(Map<String, Object> payload, String key, boolean defaultValue)
    {
        if (payload == null || !payload.containsKey(key))
        {
            return defaultValue;
        }
        Object value = payload.get(key);
        if (value instanceof Boolean)
        {
            return ((Boolean) value).booleanValue();
        }
        String normalized = StringUtils.trimToEmpty(String.valueOf(value));
        if (StringUtils.isBlank(normalized))
        {
            return defaultValue;
        }
        return "1".equals(normalized)
            || "true".equalsIgnoreCase(normalized)
            || "yes".equalsIgnoreCase(normalized)
            || "on".equalsIgnoreCase(normalized);
    }
}
