package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GkDashboardBoardCard;
import com.ruoyi.system.domain.GkDashboardCategoryCard;
import com.ruoyi.system.domain.GkDashboardGameCard;
import com.ruoyi.system.domain.GkDashboardJobCard;
import com.ruoyi.system.domain.GkDashboardOnlineUserCard;
import com.ruoyi.system.domain.GkDashboardSourceCard;
import com.ruoyi.system.domain.GkDashboardStats;
import com.ruoyi.system.domain.GkDashboardTrendPoint;

public interface GkDashboardMapper
{
    GkDashboardStats selectStats();

    List<GkDashboardCategoryCard> selectTopCategories();

    List<GkDashboardSourceCard> selectSourceCards();

    List<GkDashboardBoardCard> selectRankingBoards();

    List<GkDashboardJobCard> selectRecentJobs();

    List<GkDashboardGameCard> selectRecentGames();

    List<GkDashboardOnlineUserCard> selectOnlineUsers();

    List<GkDashboardTrendPoint> selectActiveUserTrend();

    List<GkDashboardTrendPoint> selectActiveUserTrendRealtime();

    List<GkDashboardTrendPoint> selectRetentionTrend();
}
