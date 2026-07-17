package com.ruoyi.system.domain;

import java.util.Date;

public class GkUserLibrary
{
    private Long libraryId;
    private Long userId;
    private Long gameId;
    private Long versionId;
    private String libraryStatus;
    private Date lastDownloadAt;
    private Date createTime;
    private Date updateTime;

    public Long getLibraryId()
    {
        return libraryId;
    }

    public void setLibraryId(Long libraryId)
    {
        this.libraryId = libraryId;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public Long getGameId()
    {
        return gameId;
    }

    public void setGameId(Long gameId)
    {
        this.gameId = gameId;
    }

    public Long getVersionId()
    {
        return versionId;
    }

    public void setVersionId(Long versionId)
    {
        this.versionId = versionId;
    }

    public String getLibraryStatus()
    {
        return libraryStatus;
    }

    public void setLibraryStatus(String libraryStatus)
    {
        this.libraryStatus = libraryStatus;
    }

    public Date getLastDownloadAt()
    {
        return lastDownloadAt;
    }

    public void setLastDownloadAt(Date lastDownloadAt)
    {
        this.lastDownloadAt = lastDownloadAt;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }

    public Date getUpdateTime()
    {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime)
    {
        this.updateTime = updateTime;
    }
}
