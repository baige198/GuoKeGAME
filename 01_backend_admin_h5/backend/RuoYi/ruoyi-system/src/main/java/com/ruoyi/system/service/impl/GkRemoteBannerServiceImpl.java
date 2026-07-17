package com.ruoyi.system.service.impl;

import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.GkRemoteBanner;
import com.ruoyi.system.mapper.GkRemoteBannerMapper;
import com.ruoyi.system.service.IGkRemoteBannerService;

@Service
public class GkRemoteBannerServiceImpl implements IGkRemoteBannerService
{
    @Autowired
    private GkRemoteBannerMapper remoteBannerMapper;

    @Override
    public GkRemoteBanner selectRemoteBannerById(Long bannerId)
    {
        return remoteBannerMapper.selectRemoteBannerById(bannerId);
    }

    @Override
    public List<GkRemoteBanner> selectRemoteBannerList(GkRemoteBanner banner)
    {
        return remoteBannerMapper.selectRemoteBannerList(banner);
    }

    @Override
    public List<GkRemoteBanner> selectActiveRemoteBannerList()
    {
        return remoteBannerMapper.selectActiveRemoteBannerList();
    }

    @Override
    public int insertRemoteBanner(GkRemoteBanner banner)
    {
        normalizeBanner(banner);
        return remoteBannerMapper.insertRemoteBanner(banner);
    }

    @Override
    public int updateRemoteBanner(GkRemoteBanner banner)
    {
        normalizeBanner(banner);
        return remoteBannerMapper.updateRemoteBanner(banner);
    }

    @Override
    public int deleteRemoteBannerByIds(String ids)
    {
        return remoteBannerMapper.deleteRemoteBannerByIds(Convert.toStrArray(ids));
    }

    private void normalizeBanner(GkRemoteBanner banner)
    {
        banner.setImageSourceType(StringUtils.defaultIfBlank(banner.getImageSourceType(), "remote"));
        banner.setButtonText(StringUtils.defaultIfBlank(banner.getButtonText(), "查看详情"));
        banner.setThemeName(StringUtils.defaultIfBlank(banner.getThemeName(), "primary"));
        banner.setSourceType(StringUtils.defaultIfBlank(banner.getSourceType(), "custom"));
        banner.setTargetUrl(StringUtils.trimToEmpty(banner.getTargetUrl()));
        banner.setStatus(StringUtils.defaultIfBlank(banner.getStatus(), "0"));
        if (banner.getSortOrder() == null)
        {
            banner.setSortOrder(0);
        }
        if (!"game".equalsIgnoreCase(banner.getSourceType()))
        {
            banner.setLinkedGameId(null);
        }
    }
}
