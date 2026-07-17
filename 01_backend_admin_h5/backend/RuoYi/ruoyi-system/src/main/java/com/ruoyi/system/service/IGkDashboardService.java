package com.ruoyi.system.service;

import com.ruoyi.system.domain.GkDashboardStats;

public interface IGkDashboardService
{
    default GkDashboardStats selectStats()
    {
        return selectStats("30d");
    }

    GkDashboardStats selectStats(String trendMode);
}
