package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GkBatchScrapeJob extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long jobId;
    private Long sourceSiteId;
    private String siteCode;
    private String siteName;
    private String listPageUrl;
    private Integer requestedPageNo;
    private String detectedPageLabel;
    private String jobStatus;
    private Integer totalItems;
    private Integer successCount;
    private Integer failedCount;
    private Integer skippedCount;

    public Long getJobId() { return jobId; }
    public void setJobId(Long jobId) { this.jobId = jobId; }
    public Long getSourceSiteId() { return sourceSiteId; }
    public void setSourceSiteId(Long sourceSiteId) { this.sourceSiteId = sourceSiteId; }
    public String getSiteCode() { return siteCode; }
    public void setSiteCode(String siteCode) { this.siteCode = siteCode; }
    public String getSiteName() { return siteName; }
    public void setSiteName(String siteName) { this.siteName = siteName; }
    public String getListPageUrl() { return listPageUrl; }
    public void setListPageUrl(String listPageUrl) { this.listPageUrl = listPageUrl; }
    public Integer getRequestedPageNo() { return requestedPageNo; }
    public void setRequestedPageNo(Integer requestedPageNo) { this.requestedPageNo = requestedPageNo; }
    public String getDetectedPageLabel() { return detectedPageLabel; }
    public void setDetectedPageLabel(String detectedPageLabel) { this.detectedPageLabel = detectedPageLabel; }
    public String getJobStatus() { return jobStatus; }
    public void setJobStatus(String jobStatus) { this.jobStatus = jobStatus; }
    public Integer getTotalItems() { return totalItems; }
    public void setTotalItems(Integer totalItems) { this.totalItems = totalItems; }
    public Integer getSuccessCount() { return successCount; }
    public void setSuccessCount(Integer successCount) { this.successCount = successCount; }
    public Integer getFailedCount() { return failedCount; }
    public void setFailedCount(Integer failedCount) { this.failedCount = failedCount; }
    public Integer getSkippedCount() { return skippedCount; }
    public void setSkippedCount(Integer skippedCount) { this.skippedCount = skippedCount; }
}
