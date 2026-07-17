package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GkSourceSite;

public interface GkSourceSiteMapper
{
    GkSourceSite selectSourceSiteById(Long sourceSiteId);
    List<GkSourceSite> selectSourceSiteList(GkSourceSite sourceSite);
}
