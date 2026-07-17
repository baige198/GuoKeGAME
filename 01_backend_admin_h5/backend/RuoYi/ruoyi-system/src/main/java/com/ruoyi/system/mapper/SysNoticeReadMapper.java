package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.SysNotice;
import com.ruoyi.system.domain.SysNoticeRead;

public interface SysNoticeReadMapper
{
    int insertNoticeRead(SysNoticeRead record);

    int selectUnreadCount(@Param("userId") Long userId);

    int selectIsRead(@Param("noticeId") Long noticeId, @Param("userId") Long userId);

    List<SysNotice> selectNoticeListWithReadStatus(@Param("userId") Long userId, @Param("limit") int limit);

    int insertNoticeReadBatch(@Param("userId") Long userId, @Param("noticeIds") Long[] noticeIds);

    int deleteByNoticeIds(@Param("noticeIds") String[] noticeIds);

    List<Map<String, Object>> selectReadUsersByNoticeId(@Param("noticeId") Long noticeId, @Param("searchValue") String searchValue);
}
