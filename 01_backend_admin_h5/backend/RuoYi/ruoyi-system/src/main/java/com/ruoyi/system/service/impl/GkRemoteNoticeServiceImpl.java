package com.ruoyi.system.service.impl;

import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.GkRemoteNotice;
import com.ruoyi.system.mapper.GkRemoteNoticeMapper;
import com.ruoyi.system.service.IGkRemoteNoticeService;

@Service
public class GkRemoteNoticeServiceImpl implements IGkRemoteNoticeService
{
    @Autowired
    private GkRemoteNoticeMapper remoteNoticeMapper;

    @Override
    public GkRemoteNotice selectRemoteNoticeById(Long remoteNoticeId)
    {
        return remoteNoticeMapper.selectRemoteNoticeById(remoteNoticeId);
    }

    @Override
    public List<GkRemoteNotice> selectRemoteNoticeList(GkRemoteNotice notice)
    {
        return remoteNoticeMapper.selectRemoteNoticeList(notice);
    }

    @Override
    public GkRemoteNotice selectActiveRemoteNotice()
    {
        List<GkRemoteNotice> list = remoteNoticeMapper.selectActiveRemoteNoticeList();
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    @Override
    public int insertRemoteNotice(GkRemoteNotice notice)
    {
        normalizeNotice(notice);
        return remoteNoticeMapper.insertRemoteNotice(notice);
    }

    @Override
    public int updateRemoteNotice(GkRemoteNotice notice)
    {
        normalizeNotice(notice);
        return remoteNoticeMapper.updateRemoteNotice(notice);
    }

    @Override
    public int deleteRemoteNoticeByIds(String ids)
    {
        return remoteNoticeMapper.deleteRemoteNoticeByIds(Convert.toStrArray(ids));
    }

    private void normalizeNotice(GkRemoteNotice notice)
    {
        notice.setImageSourceType(StringUtils.defaultIfBlank(notice.getImageSourceType(), "remote"));
        notice.setButtonText(StringUtils.defaultIfBlank(notice.getButtonText(), "立即查看"));
        notice.setTargetUrl(StringUtils.trimToEmpty(notice.getTargetUrl()));
        String frequencyMode = StringUtils.defaultIfBlank(notice.getFrequencyMode(), "once");
        if ("three".equalsIgnoreCase(frequencyMode))
        {
            frequencyMode = "thrice";
        }
        notice.setFrequencyMode(frequencyMode);
        notice.setStatus(StringUtils.defaultIfBlank(notice.getStatus(), "0"));
        if (notice.getSortOrder() == null)
        {
            notice.setSortOrder(0);
        }
    }
}
