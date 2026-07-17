package com.ruoyi.system.service.front;

import java.util.Map;

public interface IGkFrontApiService
{
    Map<String, Object> buildHomeFeed(Long userId);

    Map<String, Object> buildHomeSiteStats();

    Map<String, Object> buildRankOverview();

    Map<String, Object> buildHotRankScenes();

    Map<String, Object> buildSearchDiscovery();

    Map<String, Object> buildSearchResults(String keyword);

    Map<String, Object> buildGameDetail(Long gameId, Long userId);

    Map<String, Object> recordGameTransfer(Long gameId);

    Map<String, Object> buildDailyCheckin(Long userId);

    Map<String, Object> performDailyCheckin(Long userId);

    Map<String, Object> recordVisit(Map<String, Object> payload, String ipaddr, String userAgent);

    Map<String, Object> buildPlayerOverview(Long userId);

    Map<String, Object> buildPlayerLibrary(Long userId);

    Map<String, Object> buildPlayerFavorites(Long userId);

    Map<String, Object> toggleFavorite(Long userId, Long gameId);

    Map<String, Object> queueLibraryGame(Long userId, Long gameId);

    Map<String, Object> advanceLibraryGame(Long userId, Long gameId);

    Map<String, Object> buildPlayerNotifications(Long userId);

    Map<String, Object> buildNotificationSettings(Long userId);

    Map<String, Object> updateNotificationSettings(Long userId, Map<String, Object> payload);

    Map<String, Object> markNotificationRead(Long userId, Long noticeId);

    Map<String, Object> buildLatestClientRelease(String platform, String channel);

    Map<String, Object> buildDownloadHubData();

    Map<String, Object> buildFooterQrConfig();

    Map<String, Object> submitRankMessage(Map<String, Object> payload);

    Map<String, Object> buildWallpaperDiscovery();

    Map<String, Object> buildWallpaperList(Long categoryId, Integer page, Integer limit);
}
