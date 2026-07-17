package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GkSourceSite extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long sourceSiteId;
    private String siteCode;
    private String siteName;
    private String baseUrl;
    private String searchUrlTemplate;
    private String detailMatchRule;
    private String status;

    public Long getSourceSiteId() { return sourceSiteId; }
    public void setSourceSiteId(Long sourceSiteId) { this.sourceSiteId = sourceSiteId; }
    public String getSiteCode() { return siteCode; }
    public void setSiteCode(String siteCode) { this.siteCode = siteCode; }
    public String getSiteName() { return siteName; }
    public void setSiteName(String siteName) { this.siteName = siteName; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getSearchUrlTemplate() { return searchUrlTemplate; }
    public void setSearchUrlTemplate(String searchUrlTemplate) { this.searchUrlTemplate = searchUrlTemplate; }
    public String getDetailMatchRule() { return detailMatchRule; }
    public void setDetailMatchRule(String detailMatchRule) { this.detailMatchRule = detailMatchRule; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
