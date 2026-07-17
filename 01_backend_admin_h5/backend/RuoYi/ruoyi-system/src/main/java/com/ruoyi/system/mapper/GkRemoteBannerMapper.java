package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GkRemoteBanner;

public interface GkRemoteBannerMapper
{
    GkRemoteBanner selectRemoteBannerById(Long bannerId);
    List<GkRemoteBanner> selectRemoteBannerList(GkRemoteBanner banner);
    List<GkRemoteBanner> selectActiveRemoteBannerList();
    int insertRemoteBanner(GkRemoteBanner banner);
    int updateRemoteBanner(GkRemoteBanner banner);
    int deleteRemoteBannerByIds(String[] bannerIds);
}
