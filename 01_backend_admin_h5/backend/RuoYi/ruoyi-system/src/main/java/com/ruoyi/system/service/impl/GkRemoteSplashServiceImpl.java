package com.ruoyi.system.service.impl;

import java.util.Calendar;
import java.util.Date;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.GkRemoteSplash;
import com.ruoyi.system.mapper.GkRemoteSplashMapper;
import com.ruoyi.system.service.IGkRemoteSplashService;

@Service
public class GkRemoteSplashServiceImpl implements IGkRemoteSplashService
{
    @Autowired
    private GkRemoteSplashMapper remoteSplashMapper;

    @Override
    public GkRemoteSplash selectRemoteSplashById(Long splashId)
    {
        return remoteSplashMapper.selectRemoteSplashById(splashId);
    }

    @Override
    public List<GkRemoteSplash> selectRemoteSplashList(GkRemoteSplash splash)
    {
        return remoteSplashMapper.selectRemoteSplashList(splash);
    }

    @Override
    public GkRemoteSplash selectActiveRemoteSplash()
    {
        List<GkRemoteSplash> list = remoteSplashMapper.selectActiveRemoteSplashList();
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    @Override
    public int insertRemoteSplash(GkRemoteSplash splash)
    {
        normalizeSplash(splash);
        return remoteSplashMapper.insertRemoteSplash(splash);
    }

    @Override
    public int updateRemoteSplash(GkRemoteSplash splash)
    {
        normalizeSplash(splash);
        return remoteSplashMapper.updateRemoteSplash(splash);
    }

    @Override
    public int deleteRemoteSplashByIds(String ids)
    {
        return remoteSplashMapper.deleteRemoteSplashByIds(Convert.toStrArray(ids));
    }

    private void normalizeSplash(GkRemoteSplash splash)
    {
        splash.setTargetUrl(StringUtils.trimToEmpty(splash.getTargetUrl()));
        splash.setImageSourceType(StringUtils.defaultIfBlank(splash.getImageSourceType(), "remote"));
        splash.setCycleType(StringUtils.defaultIfBlank(splash.getCycleType(), "permanent"));
        splash.setStatus(StringUtils.defaultIfBlank(splash.getStatus(), "0"));
        if (splash.getSortOrder() == null)
        {
            splash.setSortOrder(0);
        }

        Date startAt = splash.getActiveFrom();
        if (startAt == null)
        {
            startAt = new Date();
            splash.setActiveFrom(startAt);
        }

        if ("permanent".equalsIgnoreCase(splash.getCycleType()))
        {
            splash.setActiveTo(null);
            return;
        }

        if (splash.getActiveTo() == null)
        {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(startAt);
            if ("3d".equalsIgnoreCase(splash.getCycleType()))
            {
                calendar.add(Calendar.DAY_OF_MONTH, 3);
            }
            else if ("7d".equalsIgnoreCase(splash.getCycleType()))
            {
                calendar.add(Calendar.DAY_OF_MONTH, 7);
            }
            else if ("30d".equalsIgnoreCase(splash.getCycleType()))
            {
                calendar.add(Calendar.DAY_OF_MONTH, 30);
            }
            splash.setActiveTo(calendar.getTime());
        }
    }
}
