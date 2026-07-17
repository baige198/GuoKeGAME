package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.ruoyi.system.domain.GkUserFavorite;

public interface GkUserFavoriteMapper
{
    @Select("select favorite_id as favoriteId, user_id as userId, game_id as gameId, create_time as createTime"
        + " from gk_user_favorite where user_id = #{userId} order by favorite_id desc")
    List<GkUserFavorite> selectByUserId(@Param("userId") Long userId);

    @Select("select count(1) from gk_user_favorite where user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);

    @Select("select count(1) from gk_user_favorite where user_id = #{userId} and game_id = #{gameId}")
    int countByUserIdAndGameId(@Param("userId") Long userId, @Param("gameId") Long gameId);

    @Insert("insert ignore into gk_user_favorite (user_id, game_id, create_time) values (#{userId}, #{gameId}, now())")
    int insertFavorite(@Param("userId") Long userId, @Param("gameId") Long gameId);

    @Delete("delete from gk_user_favorite where user_id = #{userId} and game_id = #{gameId}")
    int deleteFavorite(@Param("userId") Long userId, @Param("gameId") Long gameId);

    @Delete("delete from gk_user_favorite where game_id = #{gameId}")
    int deleteFavoriteByGameId(@Param("gameId") Long gameId);
}
