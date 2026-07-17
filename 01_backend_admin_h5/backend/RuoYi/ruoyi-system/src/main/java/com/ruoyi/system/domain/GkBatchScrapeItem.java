package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GkBatchScrapeItem extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long itemId;
    private Long jobId;
    private String detailUrl;
    private String itemTitle;
    private Integer sortOrder;
    private String itemStatus;
    private Long createdGameId;
    private String errorMessage;

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }
    public Long getJobId() { return jobId; }
    public void setJobId(Long jobId) { this.jobId = jobId; }
    public String getDetailUrl() { return detailUrl; }
    public void setDetailUrl(String detailUrl) { this.detailUrl = detailUrl; }
    public String getItemTitle() { return itemTitle; }
    public void setItemTitle(String itemTitle) { this.itemTitle = itemTitle; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getItemStatus() { return itemStatus; }
    public void setItemStatus(String itemStatus) { this.itemStatus = itemStatus; }
    public Long getCreatedGameId() { return createdGameId; }
    public void setCreatedGameId(Long createdGameId) { this.createdGameId = createdGameId; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
