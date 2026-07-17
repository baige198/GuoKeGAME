package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import com.ruoyi.system.domain.GkUserLibrary;

public interface GkUserLibraryMapper
{
    @Select("select library_id as libraryId, user_id as userId, game_id as gameId, version_id as versionId,"
        + " library_status as libraryStatus, last_download_at as lastDownloadAt, create_time as createTime, update_time as updateTime"
        + " from gk_user_library where user_id = #{userId} order by update_time desc, library_id desc")
    List<GkUserLibrary> selectByUserId(@Param("userId") Long userId);

    @Select("select library_id as libraryId, user_id as userId, game_id as gameId, version_id as versionId,"
        + " library_status as libraryStatus, last_download_at as lastDownloadAt, create_time as createTime, update_time as updateTime"
        + " from gk_user_library where user_id = #{userId} and game_id = #{gameId} limit 1")
    GkUserLibrary selectByUserIdAndGameId(@Param("userId") Long userId, @Param("gameId") Long gameId);

    @Select("select count(1) from gk_user_library where user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);

    @Insert("insert into gk_user_library (user_id, game_id, version_id, library_status, last_download_at, create_time, update_time)"
        + " values (#{userId}, #{gameId}, #{versionId}, #{libraryStatus}, #{lastDownloadAt}, now(), now())")
    int insertLibrary(GkUserLibrary library);

    @Update("update gk_user_library set version_id = #{versionId}, library_status = #{libraryStatus},"
        + " last_download_at = #{lastDownloadAt}, update_time = now() where library_id = #{libraryId}")
    int updateLibrary(GkUserLibrary library);

    @Delete("delete from gk_user_library where game_id = #{gameId}")
    int deleteLibraryByGameId(@Param("gameId") Long gameId);
}
