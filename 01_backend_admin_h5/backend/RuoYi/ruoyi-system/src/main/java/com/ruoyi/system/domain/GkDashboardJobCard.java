package com.ruoyi.system.domain;

import java.util.Date;

public class GkDashboardJobCard
{
    private Long jobId;
    private String siteName;
    private String requestedPageLabel;
    private String jobStatus;
    private Integer totalItems;
    private Integer successCount;
    private Integer failedCount;
    private Integer skippedCount;
    private Date updateTime;
    private String statusClass;
    private String updateTimeText;

    public Long getJobId()
    {
        return jobId;
    }

    public void setJobId(Long jobId)
    {
        this.jobId = jobId;
    }

    public String getSiteName()
    {
        return siteName;
    }

    public void setSiteName(String siteName)
    {
        this.siteName = siteName;
    }

    public String getRequestedPageLabel()
    {
        return requestedPageLabel;
    }

    public void setRequestedPageLabel(String requestedPageLabel)
    {
        this.requestedPageLabel = requestedPageLabel;
    }

    public String getJobStatus()
    {
        return jobStatus;
    }

    public void setJobStatus(String jobStatus)
    {
        this.jobStatus = jobStatus;
    }

    public Integer getTotalItems()
    {
        return totalItems;
    }

    public void setTotalItems(Integer totalItems)
    {
        this.totalItems = totalItems;
    }

    public Integer getSuccessCount()
    {
        return successCount;
    }

    public void setSuccessCount(Integer successCount)
    {
        this.successCount = successCount;
    }

    public Integer getFailedCount()
    {
        return failedCount;
    }

    public void setFailedCount(Integer failedCount)
    {
        this.failedCount = failedCount;
    }

    public Integer getSkippedCount()
    {
        return skippedCount;
    }

    public void setSkippedCount(Integer skippedCount)
    {
        this.skippedCount = skippedCount;
    }

    public Date getUpdateTime()
    {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime)
    {
        this.updateTime = updateTime;
    }

    public String getStatusClass()
    {
        return statusClass;
    }

    public void setStatusClass(String statusClass)
    {
        this.statusClass = statusClass;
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
