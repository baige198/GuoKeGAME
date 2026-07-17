package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.GkSourceSite;
import com.ruoyi.system.mapper.GkSourceSiteMapper;
import com.ruoyi.system.service.IGkSourceSiteService;

@Service
public class GkSourceSiteServiceImpl implements IGkSourceSiteService
{
    @Autowired
    private GkSourceSiteMapper sourceSiteMapper;

    @Override
    public GkSourceSite selectSourceSiteById(Long sourceSiteId)
    {
        return sourceSiteMapper.selectSourceSiteById(sourceSiteId);
    }

    @Override
    public List<GkSourceSite> selectSourceSiteList(GkSourceSite sourceSite)
    {
        return sourceSiteMapper.selectSourceSiteList(sourceSite);
    }
}
