package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkUserProfile;

public interface IGkUserProfileService
{
    GkUserProfile selectUserProfileById(Long profileId);
    List<GkUserProfile> selectUserProfileList(GkUserProfile userProfile);
    int insertUserProfile(GkUserProfile userProfile);
    int updateUserProfile(GkUserProfile userProfile);
    int deleteUserProfileByIds(String ids);
}
