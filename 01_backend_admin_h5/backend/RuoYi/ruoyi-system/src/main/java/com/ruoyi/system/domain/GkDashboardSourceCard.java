package com.ruoyi.system.domain;

public class GkDashboardSourceCard
{
    private Long sourceSiteId;
    private String siteName;
    private Long gameCount;
    private Long publishedCount;
    private Long pendingCount;

    public Long getSourceSiteId()
    {
        return sourceSiteId;
    }

    public void setSourceSiteId(Long sourceSiteId)
    {
        this.sourceSiteId = sourceSiteId;
    }

    public String getSiteName()
    {
        return siteName;
    }

    public void setSiteName(String siteName)
    {
        this.siteName = siteName;
    }

    public Long getGameCount()
    {
        return gameCount;
    }

    public void setGameCount(Long gameCount)
    {
        this.gameCount = gameCount;
    }

    public Long getPublishedCount()
    {
        return publishedCount;
    }

    public void setPublishedCount(Long publishedCount)
    {
        this.publishedCount = publishedCount;
    }

    public Long getPendingCount()
    {
        return pendingCount;
    }

    public void setPendingCount(Long pendingCount)
    {
        this.pendingCount = pendingCount;
    }
}
