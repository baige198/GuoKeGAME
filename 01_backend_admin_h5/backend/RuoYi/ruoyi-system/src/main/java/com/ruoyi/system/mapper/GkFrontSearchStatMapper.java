package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface GkFrontSearchStatMapper
{
    @Insert("insert into gk_front_search_stat (game_id, game_name, last_keyword, search_count, last_search_at, create_time, update_time) "
        + "values (#{gameId}, #{gameName}, #{keyword}, 1, now(), now(), now()) "
        + "on duplicate key update game_name = values(game_name), last_keyword = values(last_keyword), "
        + "search_count = search_count + 1, last_search_at = now(), update_time = now()")
    int recordSearch(@Param("gameId") Long gameId, @Param("gameName") String gameName, @Param("keyword") String keyword);

    @Select("select game_id as gameId, search_count as searchCount, last_keyword as lastKeyword "
        + "from gk_front_search_stat order by search_count desc, last_search_at desc limit #{limit}")
    List<Map<String, Object>> selectTopSearchStats(@Param("limit") int limit);

    @Delete("delete from gk_front_search_stat where game_id = #{gameId}")
    int deleteByGameId(@Param("gameId") Long gameId);
}
