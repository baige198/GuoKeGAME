package com.ruoyi.system.domain;

import java.util.ArrayList;
import java.util.List;

public class GkBatchScrapePreview
{
    private Long sourceSiteId;
    private String siteCode;
    private String siteName;
    private String listPageUrl;
    private Integer requestedPageNo;
    private String detectedPageLabel;
    private String note;
    private List<GkBatchScrapeItem> items = new ArrayList<GkBatchScrapeItem>();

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
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public List<GkBatchScrapeItem> getItems() { return items; }
    public void setItems(List<GkBatchScrapeItem> items) { this.items = items; }
}
