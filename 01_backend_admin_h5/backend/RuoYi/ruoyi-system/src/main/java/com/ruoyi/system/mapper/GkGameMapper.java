package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.GkGame;

public interface GkGameMapper
{
    GkGame selectGameById(Long gameId);
    GkGame selectGameBySourceUrl(String sourceUrl);
    List<GkGame> selectGameList(GkGame game);
    int insertGame(GkGame game);
    int updateGame(GkGame game);
    int updateGameCurrentVersion(Long gameId, Long currentVersionId);
    int updateGamePrimaryCategory(@Param("gameId") Long gameId, @Param("primaryCategoryId") Long primaryCategoryId, @Param("updateBy") String updateBy);
    int updateGameCategoryDisplay(@Param("gameId") Long gameId, @Param("primaryCategoryId") Long primaryCategoryId,
        @Param("tagText") String tagText, @Param("gameTypeText") String gameTypeText, @Param("updateBy") String updateBy);
    int updateGameAutoFillStatus(@Param("gameId") Long gameId, @Param("autoFillStatus") String autoFillStatus, @Param("updateBy") String updateBy);
    int updateGamePublishStatus(@Param("gameId") Long gameId, @Param("publishStatus") String publishStatus, @Param("updateBy") String updateBy);
    int updateGameRecommendStatus(@Param("gameId") Long gameId, @Param("recommendStatus") String recommendStatus, @Param("updateBy") String updateBy);
    int deleteGameByIds(String[] gameIds);
}
