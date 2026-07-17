package com.ruoyi.system.service.front;

import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.core.domain.entity.SysUser;

public interface IGkFrontAuthService
{
    Map<String, Object> login(String account, String password, HttpServletRequest request);

    Map<String, Object> register(String username, String password, String confirmPassword, HttpServletRequest request);

    SysUser resolveUserByToken(String authorization, HttpServletRequest request);

    Map<String, Object> buildCurrentUserPayload(Long userId);

    Map<String, Object> buildSecurityPayload(Long userId);

    Map<String, Object> buildPrivacySettings(Long userId);

    Map<String, Object> updateProfile(Long userId, Map<String, Object> payload);

    Map<String, Object> updatePrivacySettings(Long userId, Map<String, Object> payload);

    Map<String, Object> uploadAvatar(Long userId, MultipartFile file) throws Exception;

    Map<String, Object> changePassword(Long userId, String currentPassword, String newPassword, String confirmPassword);

    Map<String, Object> deleteAccount(Long userId);

    Map<String, Object> logout(String authorization);
}
