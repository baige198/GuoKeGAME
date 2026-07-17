package com.ruoyi.system.domain;

import java.util.Date;

public class GkDashboardGameCard
{
    private Long gameId;
    private String gameName;
    private String categoryName;
    private String publishStatus;
    private String autoFillStatus;
    private String sourceSiteName;
    private Date updateTime;
    private String updateTimeText;

    public Long getGameId()
    {
        return gameId;
    }

    public void setGameId(Long gameId)
    {
        this.gameId = gameId;
    }

    public String getGameName()
    {
        return gameName;
    }

    public void setGameName(String gameName)
    {
        this.gameName = gameName;
    }

    public String getCategoryName()
    {
        return categoryName;
    }

    public void setCategoryName(String categoryName)
    {
        this.categoryName = categoryName;
    }

    public String getPublishStatus()
    {
        return publishStatus;
    }

    public void setPublishStatus(String publishStatus)
    {
        this.publishStatus = publishStatus;
    }

    public String getAutoFillStatus()
    {
        return autoFillStatus;
    }

    public void setAutoFillStatus(String autoFillStatus)
    {
        this.autoFillStatus = autoFillStatus;
    }

    public String getSourceSiteName()
    {
        return sourceSiteName;
    }

    public void setSourceSiteName(String sourceSiteName)
    {
        this.sourceSiteName = sourceSiteName;
    }

    public Date getUpdateTime()
    {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime)
    {
        this.updateTime = updateTime;
    }

    public String getUpdateTimeText()
    {
        return updateTimeText;
    }

    public void setUpdateTimeText(String updateTimeText)
    {
        this.updateTimeText = updateTimeText;
    }
}
