package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface GkFrontNoticeReadMapper
{
    @Select("select notice_id from sys_notice_read where user_id = #{userId}")
    List<Long> selectReadNoticeIdsByUserId(@Param("userId") Long userId);

    @Select("select count(1) from sys_notice_read where user_id = #{userId} and notice_id = #{noticeId}")
    int countByUserIdAndNoticeId(@Param("userId") Long userId, @Param("noticeId") Long noticeId);

    @Insert("insert ignore into sys_notice_read (notice_id, user_id, read_time) values (#{noticeId}, #{userId}, now())")
    int insertReadRecord(@Param("userId") Long userId, @Param("noticeId") Long noticeId);
}
