package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.GkUserProfile;
import com.ruoyi.system.mapper.GkUserProfileMapper;
import com.ruoyi.system.service.IGkUserProfileService;

@Service
public class GkUserProfileServiceImpl implements IGkUserProfileService
{
    @Autowired
    private GkUserProfileMapper userProfileMapper;

    @Override
    public GkUserProfile selectUserProfileById(Long profileId) { return userProfileMapper.selectUserProfileById(profileId); }

    @Override
    public List<GkUserProfile> selectUserProfileList(GkUserProfile userProfile) { return userProfileMapper.selectUserProfileList(userProfile); }

    @Override
    public int insertUserProfile(GkUserProfile userProfile) { return userProfileMapper.insertUserProfile(userProfile); }

    @Override
    public int updateUserProfile(GkUserProfile userProfile) { return userProfileMapper.updateUserProfile(userProfile); }

    @Override
    public int deleteUserProfileByIds(String ids) { return userProfileMapper.deleteUserProfileByIds(Convert.toStrArray(ids)); }
}
