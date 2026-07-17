package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkSourceSite;

public interface IGkSourceSiteService
{
    GkSourceSite selectSourceSiteById(Long sourceSiteId);
    List<GkSourceSite> selectSourceSiteList(GkSourceSite sourceSite);
}
