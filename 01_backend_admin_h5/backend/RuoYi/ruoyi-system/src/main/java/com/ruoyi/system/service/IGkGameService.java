package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkGame;
import com.ruoyi.system.domain.GkScrapePayload;

public interface IGkGameService
{
    GkGame selectGameById(Long gameId);
    GkGame selectGameBySourceUrl(String sourceUrl);
    List<GkGame> selectGameList(GkGame game);
    int insertGame(GkGame game);
    int insertSiteScrapedGame(GkGame game, String operator);
    int updateGame(GkGame game);
    int applyScrapePayloadToGame(Long gameId, GkScrapePayload payload, String updateBy);
    int updateGameAutoFillStatus(Long gameId, String autoFillStatus, String updateBy);
    int updateGamePublishStatus(Long gameId, String publishStatus, String updateBy);
    int updateGameRecommendStatus(Long gameId, String recommendStatus, String updateBy);
    int sanitizeGameScreenshots(Long gameId, String updateBy);
    int deleteGameByIds(String ids);
}
