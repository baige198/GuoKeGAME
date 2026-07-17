package com.ruoyi.system.domain;

import java.util.ArrayList;
import java.util.List;

public class GkDashboardStats
{
    private Long gameCount;
    private Long publishedGameCount;
    private Long pendingGameCount;
    private Long pendingFillCount;
    private Long recommendedGameCount;
    private Long categoryCount;
    private Long rankedCategoryCount;
    private Long rankingBoardCount;
    private Long activeRankingBoardCount;
    private Long rankingEntryCount;
    private Long userCount;
    private Long activeUser7dCount;
    private Long activeUser30dCount;
    private Long onlineUserCount;
    private Long favoritesCount;
    private Long libraryCount;
    private Long loginSuccess7dCount;
    private Long loginFail7dCount;
    private Long policyCount;
    private Long sourceSiteCount;
    private Long activeSourceSiteCount;
    private Long clientVersionCount;
    private Long gameVersionCount;
    private Long coverReadyCount;
    private Long iconReadyCount;
    private Long screenshotReadyCount;
    private Long batchJobCount;
    private Long queuedJobCount;
    private Long runningJobCount;
    private Long completedJobCount;
    private Long failedJobCount;
    private Long pendingBatchItemCount;
    private String currentClientVersion;
    private String trendLinePath;
    private String trendAreaPath;
    private String trendPeakLabel;
    private Long trendPeakValue;
    private String trendDescription;
    private String trendLabelStart;
    private String trendLabelMidA;
    private String trendLabelMidB;
    private String trendLabelEnd;
    private String trendLatestLabel;
    private Long trendLatestValue;

    private List<GkDashboardCategoryCard> topCategories = new ArrayList<GkDashboardCategoryCard>();
    private List<GkDashboardSourceCard> sourceCards = new ArrayList<GkDashboardSourceCard>();
    private List<GkDashboardBoardCard> rankingBoards = new ArrayList<GkDashboardBoardCard>();
    private List<GkDashboardJobCard> recentJobs = new ArrayList<GkDashboardJobCard>();
    private List<GkDashboardGameCard> recentGames = new ArrayList<GkDashboardGameCard>();
    private List<GkDashboardOnlineUserCard> onlineUsers = new ArrayList<GkDashboardOnlineUserCard>();
    private List<GkDashboardTrendPoint> activeUserTrend = new ArrayList<GkDashboardTrendPoint>();

    public Long getGameCount()
    {
        return gameCount;
    }

    public void setGameCount(Long gameCount)
    {
        this.gameCount = gameCount;
    }

    public Long getPublishedGameCount()
    {
        return publishedGameCount;
    }

    public void setPublishedGameCount(Long publishedGameCount)
    {
        this.publishedGameCount = publishedGameCount;
    }

    public Long getPendingGameCount()
    {
        return pendingGameCount;
    }

    public void setPendingGameCount(Long pendingGameCount)
    {
        this.pendingGameCount = pendingGameCount;
    }

    public Long getPendingFillCount()
    {
        return pendingFillCount;
    }

    public void setPendingFillCount(Long pendingFillCount)
    {
        this.pendingFillCount = pendingFillCount;
    }

    public Long getRecommendedGameCount()
    {
        return recommendedGameCount;
    }

    public void setRecommendedGameCount(Long recommendedGameCount)
    {
        this.recommendedGameCount = recommendedGameCount;
    }

    public Long getCategoryCount()
    {
        return categoryCount;
    }

    public void setCategoryCount(Long categoryCount)
    {
        this.categoryCount = categoryCount;
    }

    public Long getRankedCategoryCount()
    {
        return rankedCategoryCount;
    }

    public void setRankedCategoryCount(Long rankedCategoryCount)
    {
        this.rankedCategoryCount = rankedCategoryCount;
    }

    public Long getRankingBoardCount()
    {
        return rankingBoardCount;
    }

    public void setRankingBoardCount(Long rankingBoardCount)
    {
        this.rankingBoardCount = rankingBoardCount;
    }

    public Long getActiveRankingBoardCount()
    {
        return activeRankingBoardCount;
    }

    public void setActiveRankingBoardCount(Long activeRankingBoardCount)
    {
        this.activeRankingBoardCount = activeRankingBoardCount;
    }

    public Long getRankingEntryCount()
    {
        return rankingEntryCount;
    }

    public void setRankingEntryCount(Long rankingEntryCount)
    {
        this.rankingEntryCount = rankingEntryCount;
    }

    public Long getUserCount()
    {
        return userCount;
    }

    public void setUserCount(Long userCount)
    {
        this.userCount = userCount;
    }

    public Long getActiveUser7dCount()
    {
        return activeUser7dCount;
    }

    public void setActiveUser7dCount(Long activeUser7dCount)
    {
        this.activeUser7dCount = activeUser7dCount;
    }

    public Long getActiveUser30dCount()
    {
        return activeUser30dCount;
    }

    public void setActiveUser30dCount(Long activeUser30dCount)
    {
        this.activeUser30dCount = activeUser30dCount;
    }

    public Long getOnlineUserCount()
    {
        return onlineUserCount;
    }

    public void setOnlineUserCount(Long onlineUserCount)
    {
        this.onlineUserCount = onlineUserCount;
    }

    public Long getFavoritesCount()
    {
        return favoritesCount;
    }

    public void setFavoritesCount(Long favoritesCount)
    {
        this.favoritesCount = favoritesCount;
    }

    public Long getLibraryCount()
    {
        return libraryCount;
    }

    public void setLibraryCount(Long libraryCount)
    {
        this.libraryCount = libraryCount;
    }

    public Long getLoginSuccess7dCount()
    {
        return loginSuccess7dCount;
    }

    public void setLoginSuccess7dCount(Long loginSuccess7dCount)
    {
        this.loginSuccess7dCount = loginSuccess7dCount;
    }

    public Long getLoginFail7dCount()
    {
        return loginFail7dCount;
    }

    public void setLoginFail7dCount(Long loginFail7dCount)
    {
        this.loginFail7dCount = loginFail7dCount;
    }

    public Long getPolicyCount()
    {
        return policyCount;
    }

    public void setPolicyCount(Long policyCount)
    {
        this.policyCount = policyCount;
    }

    public Long getSourceSiteCount()
    {
        return sourceSiteCount;
    }

    public void setSourceSiteCount(Long sourceSiteCount)
    {
        this.sourceSiteCount = sourceSiteCount;
    }

    public Long getActiveSourceSiteCount()
    {
        return activeSourceSiteCount;
    }

    public void setActiveSourceSiteCount(Long activeSourceSiteCount)
    {
        this.activeSourceSiteCount = activeSourceSiteCount;
    }

    public Long getClientVersionCount()
    {
        return clientVersionCount;
    }

    public void setClientVersionCount(Long clientVersionCount)
    {
        this.clientVersionCount = clientVersionCount;
    }

    public Long getGameVersionCount()
    {
        return gameVersionCount;
    }

    public void setGameVersionCount(Long gameVersionCount)
    {
        this.gameVersionCount = gameVersionCount;
    }

    public Long getCoverReadyCount()
    {
        return coverReadyCount;
    }

    public void setCoverReadyCount(Long coverReadyCount)
    {
        this.coverReadyCount = coverReadyCount;
    }

    public Long getIconReadyCount()
    {
        return iconReadyCount;
    }

    public void setIconReadyCount(Long iconReadyCount)
    {
        this.iconReadyCount = iconReadyCount;
    }

    public Long getScreenshotReadyCount()
    {
        return screenshotReadyCount;
    }

    public void setScreenshotReadyCount(Long screenshotReadyCount)
    {
        this.screenshotReadyCount = screenshotReadyCount;
    }

    public Long getBatchJobCount()
    {
        return batchJobCount;
    }

    public void setBatchJobCount(Long batchJobCount)
    {
        this.batchJobCount = batchJobCount;
    }

    public Long getQueuedJobCount()
    {
        return queuedJobCount;
    }

    public void setQueuedJobCount(Long queuedJobCount)
    {
        this.queuedJobCount = queuedJobCount;
    }

    public Long getRunningJobCount()
    {
        return runningJobCount;
    }

    public void setRunningJobCount(Long runningJobCount)
    {
        this.runningJobCount = runningJobCount;
    }

    public Long getCompletedJobCount()
    {
        return completedJobCount;
    }

    public void setCompletedJobCount(Long completedJobCount)
    {
        this.completedJobCount = completedJobCount;
    }

    public Long getFailedJobCount()
    {
        return failedJobCount;
    }

    public void setFailedJobCount(Long failedJobCount)
    {
        this.failedJobCount = failedJobCount;
    }

    public Long getPendingBatchItemCount()
    {
        return pendingBatchItemCount;
    }

    public void setPendingBatchItemCount(Long pendingBatchItemCount)
    {
        this.pendingBatchItemCount = pendingBatchItemCount;
    }

    public String getCurrentClientVersion()
    {
        return currentClientVersion;
    }

    public void setCurrentClientVersion(String currentClientVersion)
    {
        this.currentClientVersion = currentClientVersion;
    }

    public String getTrendLinePath()
    {
        return trendLinePath;
    }

    public void setTrendLinePath(String trendLinePath)
    {
        this.trendLinePath = trendLinePath;
    }

    public String getTrendAreaPath()
    {
        return trendAreaPath;
    }

    public void setTrendAreaPath(String trendAreaPath)
    {
        this.trendAreaPath = trendAreaPath;
    }

    public String getTrendPeakLabel()
    {
        return trendPeakLabel;
    }

    public void setTrendPeakLabel(String trendPeakLabel)
    {
        this.trendPeakLabel = trendPeakLabel;
    }

    public Long getTrendPeakValue()
    {
        return trendPeakValue;
    }

    public void setTrendPeakValue(Long trendPeakValue)
    {
        this.trendPeakValue = trendPeakValue;
    }

    public String getTrendDescription()
    {
        return trendDescription;
    }

    public void setTrendDescription(String trendDescription)
    {
        this.trendDescription = trendDescription;
    }

    public String getTrendLabelStart()
    {
        return trendLabelStart;
    }

    public void setTrendLabelStart(String trendLabelStart)
    {
        this.trendLabelStart = trendLabelStart;
    }

    public String getTrendLabelMidA()
    {
        return trendLabelMidA;
    }

    public void setTrendLabelMidA(String trendLabelMidA)
    {
        this.trendLabelMidA = trendLabelMidA;
    }

    public String getTrendLabelMidB()
    {
        return trendLabelMidB;
    }

    public void setTrendLabelMidB(String trendLabelMidB)
    {
        this.trendLabelMidB = trendLabelMidB;
    }

    public String getTrendLabelEnd()
    {
        return trendLabelEnd;
    }

    public void setTrendLabelEnd(String trendLabelEnd)
    {
        this.trendLabelEnd = trendLabelEnd;
    }

    public String getTrendLatestLabel()
    {
        return trendLatestLabel;
    }

    public void setTrendLatestLabel(String trendLatestLabel)
    {
        this.trendLatestLabel = trendLatestLabel;
    }

    public Long getTrendLatestValue()
    {
        return trendLatestValue;
    }

    public void setTrendLatestValue(Long trendLatestValue)
    {
        this.trendLatestValue = trendLatestValue;
    }

    public List<GkDashboardCategoryCard> getTopCategories()
    {
        return topCategories;
    }

    public void setTopCategories(List<GkDashboardCategoryCard> topCategories)
    {
        this.topCategories = topCategories;
    }

    public List<GkDashboardSourceCard> getSourceCards()
    {
        return sourceCards;
    }

    public void setSourceCards(List<GkDashboardSourceCard> sourceCards)
    {
        this.sourceCards = sourceCards;
    }

    public List<GkDashboardBoardCard> getRankingBoards()
    {
        return rankingBoards;
    }

    public void setRankingBoards(List<GkDashboardBoardCard> rankingBoards)
    {
        this.rankingBoards = rankingBoards;
    }

    public List<GkDashboardJobCard> getRecentJobs()
    {
        return recentJobs;
    }

    public void setRecentJobs(List<GkDashboardJobCard> recentJobs)
    {
        this.recentJobs = recentJobs;
    }

    public List<GkDashboardGameCard> getRecentGames()
    {
        return recentGames;
    }

    public void setRecentGames(List<GkDashboardGameCard> recentGames)
    {
        this.recentGames = recentGames;
    }

    public List<GkDashboardOnlineUserCard> getOnlineUsers()
    {
        return onlineUsers;
    }

    public void setOnlineUsers(List<GkDashboardOnlineUserCard> onlineUsers)
    {
        this.onlineUsers = onlineUsers;
    }

    public List<GkDashboardTrendPoint> getActiveUserTrend()
    {
        return activeUserTrend;
    }

    public void setActiveUserTrend(List<GkDashboardTrendPoint> activeUserTrend)
    {
        this.activeUserTrend = activeUserTrend;
    }
}
