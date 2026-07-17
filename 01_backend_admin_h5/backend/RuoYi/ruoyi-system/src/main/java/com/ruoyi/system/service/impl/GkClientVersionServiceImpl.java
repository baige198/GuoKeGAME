package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.GkClientVersion;
import com.ruoyi.system.mapper.GkClientVersionMapper;
import com.ruoyi.system.service.IGkClientVersionService;

@Service
public class GkClientVersionServiceImpl implements IGkClientVersionService
{
    @Autowired
    private GkClientVersionMapper clientVersionMapper;

    @Override
    public GkClientVersion selectClientVersionById(Long clientVersionId) { return clientVersionMapper.selectClientVersionById(clientVersionId); }
    @Override
    public List<GkClientVersion> selectClientVersionList(GkClientVersion clientVersion) { return clientVersionMapper.selectClientVersionList(clientVersion); }
    @Override
    public int insertClientVersion(GkClientVersion clientVersion) { return clientVersionMapper.insertClientVersion(clientVersion); }
    @Override
    public int updateClientVersion(GkClientVersion clientVersion) { return clientVersionMapper.updateClientVersion(clientVersion); }
    @Override
    public int deleteClientVersionByIds(String ids) { return clientVersionMapper.deleteClientVersionByIds(Convert.toStrArray(ids)); }
}
