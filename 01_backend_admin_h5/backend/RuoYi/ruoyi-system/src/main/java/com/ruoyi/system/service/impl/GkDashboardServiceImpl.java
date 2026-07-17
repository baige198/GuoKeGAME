package com.ruoyi.system.service.impl;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.GkDashboardBoardCard;
import com.ruoyi.system.domain.GkDashboardCategoryCard;
import com.ruoyi.system.domain.GkDashboardGameCard;
import com.ruoyi.system.domain.GkDashboardJobCard;
import com.ruoyi.system.domain.GkDashboardOnlineUserCard;
import com.ruoyi.system.domain.GkDashboardSourceCard;
import com.ruoyi.system.domain.GkDashboardStats;
import com.ruoyi.system.domain.GkDashboardTrendPoint;
import com.ruoyi.system.mapper.GkDashboardMapper;
import com.ruoyi.system.service.IGkDashboardService;

@Service
public class GkDashboardServiceImpl implements IGkDashboardService
{
    private static final SimpleDateFormat SHORT_TIME = new SimpleDateFormat("MM-dd HH:mm");
    private static final SimpleDateFormat CLOCK_TIME = new SimpleDateFormat("HH:mm:ss");
    private static final SimpleDateFormat HOUR_LABEL = new SimpleDateFormat("HH:00");
    private static final SimpleDateFormat DAY_LABEL = new SimpleDateFormat("MM-dd");
    private static final String TABLE_FRONT_VISIT_STAT = "gk_front_visit_stat";

    @Autowired
    private GkDashboardMapper dashboardMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public GkDashboardStats selectStats(String trendMode)
    {
        ensureFrontVisitStatTable();
        GkDashboardStats stats = dashboardMapper.selectStats();
        if (stats == null)
        {
            stats = new GkDashboardStats();
        }

        normalizeStats(stats);
        stats.setTopCategories(normalizeCategories(dashboardMapper.selectTopCategories(), stats.getGameCount()));
        stats.setSourceCards(normalizeSources(dashboardMapper.selectSourceCards()));
        stats.setRankingBoards(normalizeBoards(dashboardMapper.selectRankingBoards()));
        stats.setRecentJobs(normalizeJobs(dashboardMapper.selectRecentJobs()));
        stats.setRecentGames(normalizeGames(dashboardMapper.selectRecentGames()));
        stats.setOnlineUsers(normalizeOnlineUsers(dashboardMapper.selectOnlineUsers()));

        String normalizedTrendMode = normalizeTrendMode(trendMode);
        stats.setTrendDescription(resolveTrendDescription(normalizedTrendMode));
        stats.setActiveUserTrend(normalizeTrend(selectTrendSource(normalizedTrendMode), stats, normalizedTrendMode));
        return stats;
    }

    private void ensureFrontVisitStatTable()
    {
        jdbcTemplate.execute("create table if not exists " + TABLE_FRONT_VISIT_STAT + " ("
            + "visit_id bigint not null auto_increment primary key,"
            + "visitor_id varchar(64) not null,"
            + "page_key varchar(64) not null default 'home',"
            + "route_path varchar(255) default '',"
            + "referrer varchar(500) default '',"
            + "screen_width int default null,"
            + "screen_height int default null,"
            + "ipaddr varchar(64) default '',"
            + "user_agent varchar(255) default '',"
            + "create_time datetime not null,"
            + "key idx_gk_front_visit_time (create_time),"
            + "key idx_gk_front_visit_visitor_time (visitor_id, create_time),"
            + "key idx_gk_front_visit_page_time (page_key, create_time)"
            + ") engine=InnoDB default charset=utf8mb4 collate=utf8mb4_general_ci");
    }

    private List<GkDashboardTrendPoint> selectTrendSource(String trendMode)
    {
        String normalizedMode = normalizeTrendMode(trendMode);
        if ("realtime".equals(normalizedMode))
        {
            return dashboardMapper.selectActiveUserTrendRealtime();
        }
        if ("retention".equals(normalizedMode))
        {
            return dashboardMapper.selectRetentionTrend();
        }
        return dashboardMapper.selectActiveUserTrend();
    }

    private void normalizeStats(GkDashboardStats stats)
    {
        stats.setGameCount(defaultLong(stats.getGameCount()));
        stats.setPublishedGameCount(defaultLong(stats.getPublishedGameCount()));
        stats.setPendingGameCount(defaultLong(stats.getPendingGameCount()));
        stats.setPendingFillCount(defaultLong(stats.getPendingFillCount()));
        stats.setRecommendedGameCount(defaultLong(stats.getRecommendedGameCount()));
        stats.setCategoryCount(defaultLong(stats.getCategoryCount()));
        stats.setRankedCategoryCount(defaultLong(stats.getRankedCategoryCount()));
        stats.setRankingBoardCount(defaultLong(stats.getRankingBoardCount()));
        stats.setActiveRankingBoardCount(defaultLong(stats.getActiveRankingBoardCount()));
        stats.setRankingEntryCount(defaultLong(stats.getRankingEntryCount()));
        stats.setUserCount(defaultLong(stats.getUserCount()));
        stats.setActiveUser7dCount(defaultLong(stats.getActiveUser7dCount()));
        stats.setActiveUser30dCount(defaultLong(stats.getActiveUser30dCount()));
        stats.setOnlineUserCount(defaultLong(stats.getOnlineUserCount()));
        stats.setFavoritesCount(defaultLong(stats.getFavoritesCount()));
        stats.setLibraryCount(defaultLong(stats.getLibraryCount()));
        stats.setLoginSuccess7dCount(defaultLong(stats.getLoginSuccess7dCount()));
        stats.setLoginFail7dCount(defaultLong(stats.getLoginFail7dCount()));
        stats.setPolicyCount(defaultLong(stats.getPolicyCount()));
        stats.setSourceSiteCount(defaultLong(stats.getSourceSiteCount()));
        stats.setActiveSourceSiteCount(defaultLong(stats.getActiveSourceSiteCount()));
        stats.setClientVersionCount(defaultLong(stats.getClientVersionCount()));
        stats.setGameVersionCount(defaultLong(stats.getGameVersionCount()));
        stats.setCoverReadyCount(defaultLong(stats.getCoverReadyCount()));
        stats.setIconReadyCount(defaultLong(stats.getIconReadyCount()));
        stats.setScreenshotReadyCount(defaultLong(stats.getScreenshotReadyCount()));
        stats.setBatchJobCount(defaultLong(stats.getBatchJobCount()));
        stats.setQueuedJobCount(defaultLong(stats.getQueuedJobCount()));
        stats.setRunningJobCount(defaultLong(stats.getRunningJobCount()));
        stats.setCompletedJobCount(defaultLong(stats.getCompletedJobCount()));
        stats.setFailedJobCount(defaultLong(stats.getFailedJobCount()));
        stats.setPendingBatchItemCount(defaultLong(stats.getPendingBatchItemCount()));
        if (isBlank(stats.getCurrentClientVersion()))
        {
            stats.setCurrentClientVersion("-");
        }
    }

    private List<GkDashboardCategoryCard> normalizeCategories(List<GkDashboardCategoryCard> items, Long totalGames)
    {
        long total = totalGames == null ? 0L : totalGames.longValue();
        for (GkDashboardCategoryCard item : items)
        {
            item.setGameCount(defaultLong(item.getGameCount()));
            item.setPublishedCount(defaultLong(item.getPublishedCount()));
            if (isBlank(item.getCategoryName()))
            {
                item.setCategoryName("未分类");
            }
            int percent = 0;
            if (total > 0)
            {
                percent = (int) Math.min(100L, Math.round(item.getGameCount() * 100.0 / total));
            }
            item.setProgressPercent(percent);
        }
        return items;
    }

    private List<GkDashboardSourceCard> normalizeSources(List<GkDashboardSourceCard> items)
    {
        for (GkDashboardSourceCard item : items)
        {
            item.setGameCount(defaultLong(item.getGameCount()));
            item.setPublishedCount(defaultLong(item.getPublishedCount()));
            item.setPendingCount(defaultLong(item.getPendingCount()));
            if (isBlank(item.getSiteName()))
            {
                item.setSiteName("未知站点");
            }
        }
        return items;
    }

    private List<GkDashboardBoardCard> normalizeBoards(List<GkDashboardBoardCard> items)
    {
        for (GkDashboardBoardCard item : items)
        {
            item.setEntryCount(defaultLong(item.getEntryCount()));
            if ("0".equals(item.getStatus()))
            {
                item.setStatusText("启用中");
                item.setStatusClass(" green");
            }
            else
            {
                item.setStatusText("已停用");
                item.setStatusClass(" gray");
            }
            if (isBlank(item.getBoardType()))
            {
                item.setBoardType("综合榜单");
            }
        }
        return items;
    }

    private List<GkDashboardJobCard> normalizeJobs(List<GkDashboardJobCard> items)
    {
        for (GkDashboardJobCard item : items)
        {
            item.setTotalItems(defaultInteger(item.getTotalItems()));
            item.setSuccessCount(defaultInteger(item.getSuccessCount()));
            item.setFailedCount(defaultInteger(item.getFailedCount()));
            item.setSkippedCount(defaultInteger(item.getSkippedCount()));
            item.setUpdateTimeText(format(item.getUpdateTime(), SHORT_TIME, "-"));
            if ("completed".equals(item.getJobStatus()))
            {
                item.setStatusClass(" green");
            }
            else if ("failed".equals(item.getJobStatus()))
            {
                item.setStatusClass(" orange");
            }
            else if ("running".equals(item.getJobStatus()))
            {
                item.setStatusClass("");
            }
            else
            {
                item.setStatusClass(" gray");
            }
            if (isBlank(item.getSiteName()))
            {
                item.setSiteName("未知站点");
            }
            if (isBlank(item.getRequestedPageLabel()))
            {
                item.setRequestedPageLabel("自动");
            }
        }
        return items;
    }

    private List<GkDashboardGameCard> normalizeGames(List<GkDashboardGameCard> items)
    {
        for (GkDashboardGameCard item : items)
        {
            if (isBlank(item.getCategoryName()))
            {
                item.setCategoryName("未分类");
            }
            if (isBlank(item.getSourceSiteName()))
            {
                item.setSourceSiteName("手动录入");
            }
            if (isBlank(item.getPublishStatus()))
            {
                item.setPublishStatus("draft");
            }
            if (isBlank(item.getAutoFillStatus()))
            {
                item.setAutoFillStatus("pending");
            }
            item.setUpdateTimeText(format(item.getUpdateTime(), SHORT_TIME, "-"));
        }
        return items;
    }

    private List<GkDashboardOnlineUserCard> normalizeOnlineUsers(List<GkDashboardOnlineUserCard> items)
    {
        for (GkDashboardOnlineUserCard item : items)
        {
            if (isBlank(item.getLoginName()))
            {
                item.setLoginName("-");
            }
            if (isBlank(item.getIpaddr()))
            {
                item.setIpaddr("-");
            }
            if (isBlank(item.getBrowser()))
            {
                item.setBrowser("-");
            }
            if (isBlank(item.getOs()))
            {
                item.setOs("-");
            }
            item.setLastAccessTimeText(format(item.getLastAccessTime(), CLOCK_TIME, "--:--:--"));
        }
        return items;
    }

    private List<GkDashboardTrendPoint> normalizeTrend(List<GkDashboardTrendPoint> rawItems, GkDashboardStats stats, String trendMode)
    {
        List<GkDashboardTrendPoint> items = new ArrayList<GkDashboardTrendPoint>();
        Map<String, Long> countMap = new HashMap<String, Long>();
        if (rawItems != null)
        {
            for (GkDashboardTrendPoint item : rawItems)
            {
                if (item.getStatDate() != null)
                {
                    String key = "realtime".equals(trendMode)
                        ? HOUR_LABEL.format(item.getStatDate())
                        : DAY_LABEL.format(item.getStatDate());
                    countMap.put(key, defaultLong(item.getActiveCount()));
                }
            }
        }

        Calendar calendar = Calendar.getInstance();
        int pointCount = "realtime".equals(trendMode) ? 24 : 30;
        if ("realtime".equals(trendMode))
        {
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            calendar.add(Calendar.HOUR_OF_DAY, -23);
        }
        else
        {
            calendar.add(Calendar.DAY_OF_MONTH, -29);
        }

        long maxValue = 0L;
        GkDashboardTrendPoint peakPoint = null;
        for (int i = 0; i < pointCount; i++)
        {
            Date current = calendar.getTime();
            String label = "realtime".equals(trendMode) ? HOUR_LABEL.format(current) : DAY_LABEL.format(current);
            GkDashboardTrendPoint point = new GkDashboardTrendPoint();
            point.setStatDate(current);
            point.setDayLabel(label);
            point.setActiveCount(countMap.containsKey(label) ? countMap.get(label) : 0L);
            items.add(point);
            if (point.getActiveCount() >= maxValue)
            {
                maxValue = point.getActiveCount();
                peakPoint = point;
            }
            if ("realtime".equals(trendMode))
            {
                calendar.add(Calendar.HOUR_OF_DAY, 1);
            }
            else
            {
                calendar.add(Calendar.DAY_OF_MONTH, 1);
            }
        }

        buildTrendGeometry(items, stats, maxValue, peakPoint);
        return items;
    }

    private void buildTrendGeometry(List<GkDashboardTrendPoint> items, GkDashboardStats stats, long maxValue, GkDashboardTrendPoint peakPoint)
    {
        if (items.isEmpty())
        {
            stats.setTrendLinePath("M0,220 L1000,220");
            stats.setTrendAreaPath("M0,220 L1000,220 L1000,300 L0,300 Z");
            stats.setTrendPeakLabel("-");
            stats.setTrendPeakValue(0L);
            stats.setTrendLabelStart("-");
            stats.setTrendLabelMidA("-");
            stats.setTrendLabelMidB("-");
            stats.setTrendLabelEnd("-");
            stats.setTrendLatestLabel("-");
            stats.setTrendLatestValue(0L);
            return;
        }

        double baseline = 248d;
        double topLine = 78d;
        double range = Math.max(1d, baseline - topLine);
        double divisor = Math.max(1d, maxValue);
        int size = items.size();

        StringBuilder line = new StringBuilder();
        StringBuilder area = new StringBuilder();
        for (int i = 0; i < size; i++)
        {
            GkDashboardTrendPoint point = items.get(i);
            double x = size == 1 ? 0d : (1000d / (size - 1)) * i;
            double y = baseline - ((point.getActiveCount() * range) / divisor);
            point.setXPercent(Math.max(0d, Math.min(100d, x / 10d)));
            point.setYPercent(Math.max(0d, Math.min(100d, y / 3d)));
            String command = i == 0 ? "M" : " L";
            line.append(command).append(formatDecimal(x)).append(",").append(formatDecimal(y));
            area.append(command).append(formatDecimal(x)).append(",").append(formatDecimal(y));
        }
        area.append(" L1000,300 L0,300 Z");

        stats.setTrendLinePath(line.toString());
        stats.setTrendAreaPath(area.toString());
        stats.setTrendPeakLabel(peakPoint == null ? DAY_LABEL.format(new Date()) : peakPoint.getDayLabel());
        stats.setTrendPeakValue(peakPoint == null ? 0L : peakPoint.getActiveCount());
        stats.setTrendLabelStart(items.get(0).getDayLabel());
        stats.setTrendLabelMidA(items.get(Math.min(size - 1, size / 3)).getDayLabel());
        stats.setTrendLabelMidB(items.get(Math.min(size - 1, (size * 2) / 3)).getDayLabel());
        stats.setTrendLabelEnd(items.get(size - 1).getDayLabel());
        stats.setTrendLatestLabel(items.get(size - 1).getDayLabel());
        stats.setTrendLatestValue(items.get(size - 1).getActiveCount());
    }

    private String normalizeTrendMode(String trendMode)
    {
        if ("realtime".equalsIgnoreCase(trendMode))
        {
            return "realtime";
        }
        if ("retention".equalsIgnoreCase(trendMode))
        {
            return "retention";
        }
        return "30d";
    }

    private String resolveTrendDescription(String trendMode)
    {
        if ("realtime".equals(trendMode))
        {
            return "基于最近 24 小时 H5 真实访问行为绘制活跃波动，帮助我们快速判断当前在线热度。";
        }
        if ("retention".equals(trendMode))
        {
            return "基于连续 H5 访问访客绘制留存趋势，用来观察用户回访质量与稳定度。";
        }
        return "基于最近 30 天 H5 真实访问行为绘制活跃趋势，用来观察用户留存温度与运营波峰。";
    }

    private String formatDecimal(double value)
    {
        return String.format(java.util.Locale.US, "%.2f", value);
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }

    private Long defaultLong(Long value)
    {
        return value == null ? 0L : value;
    }

    private Integer defaultInteger(Integer value)
    {
        return value == null ? 0 : value;
    }

    private String format(Date value, SimpleDateFormat formatter, String fallback)
    {
        return value == null ? fallback : formatter.format(value);
    }
}
