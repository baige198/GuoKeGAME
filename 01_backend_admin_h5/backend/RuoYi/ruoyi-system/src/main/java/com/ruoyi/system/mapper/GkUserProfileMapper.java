package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Date;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.GkUserProfile;

public interface GkUserProfileMapper
{
    GkUserProfile selectUserProfileById(Long profileId);
    List<GkUserProfile> selectUserProfileList(GkUserProfile userProfile);
    int insertUserProfile(GkUserProfile userProfile);
    int updateUserProfile(GkUserProfile userProfile);
    int updateProfileCoreFields(@Param("userId") Long userId,
        @Param("nickname") String nickname,
        @Param("bio") String bio,
        @Param("gender") String gender,
        @Param("birthday") Date birthday,
        @Param("avatarUrl") String avatarUrl,
        @Param("updateBy") String updateBy);
    int deleteUserProfileByIds(String[] profileIds);
}
