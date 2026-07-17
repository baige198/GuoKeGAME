package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GkRemoteNotice;

public interface GkRemoteNoticeMapper
{
    GkRemoteNotice selectRemoteNoticeById(Long remoteNoticeId);
    List<GkRemoteNotice> selectRemoteNoticeList(GkRemoteNotice notice);
    List<GkRemoteNotice> selectActiveRemoteNoticeList();
    int insertRemoteNotice(GkRemoteNotice notice);
    int updateRemoteNotice(GkRemoteNotice notice);
    int deleteRemoteNoticeByIds(String[] remoteNoticeIds);
}
