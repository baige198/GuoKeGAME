package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.GkGameVersion;
import com.ruoyi.system.mapper.GkGameVersionMapper;
import com.ruoyi.system.service.IGkGameVersionService;

@Service
public class GkGameVersionServiceImpl implements IGkGameVersionService
{
    @Autowired
    private GkGameVersionMapper gameVersionMapper;

    @Override
    public GkGameVersion selectGameVersionById(Long versionId) { return gameVersionMapper.selectGameVersionById(versionId); }

    @Override
    public List<GkGameVersion> selectGameVersionList(GkGameVersion gameVersion) { return gameVersionMapper.selectGameVersionList(gameVersion); }

    @Override
    public int insertGameVersion(GkGameVersion gameVersion) { return gameVersionMapper.insertGameVersion(gameVersion); }

    @Override
    public int updateGameVersion(GkGameVersion gameVersion) { return gameVersionMapper.updateGameVersion(gameVersion); }

    @Override
    public int deleteGameVersionByIds(String ids) { return gameVersionMapper.deleteGameVersionByIds(Convert.toStrArray(ids)); }
}
