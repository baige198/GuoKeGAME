package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkRemoteNotice;

public interface IGkRemoteNoticeService
{
    GkRemoteNotice selectRemoteNoticeById(Long remoteNoticeId);
    List<GkRemoteNotice> selectRemoteNoticeList(GkRemoteNotice notice);
    GkRemoteNotice selectActiveRemoteNotice();
    int insertRemoteNotice(GkRemoteNotice notice);
    int updateRemoteNotice(GkRemoteNotice notice);
    int deleteRemoteNoticeByIds(String ids);
}
