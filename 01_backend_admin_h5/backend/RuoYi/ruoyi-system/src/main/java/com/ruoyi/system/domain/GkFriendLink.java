package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GkFriendLink extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long linkId;
    private String linkName;
    private String linkUrl;
    private String status;
    private Integer sortOrder;

    public Long getLinkId() { return linkId; }
    public void setLinkId(Long linkId) { this.linkId = linkId; }
    public String getLinkName() { return linkName; }
    public void setLinkName(String linkName) { this.linkName = linkName; }
    public String getLinkUrl() { return linkUrl; }
    public void setLinkUrl(String linkUrl) { this.linkUrl = linkUrl; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
