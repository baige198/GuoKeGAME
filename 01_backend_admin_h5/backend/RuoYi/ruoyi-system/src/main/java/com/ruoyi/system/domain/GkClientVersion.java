package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GkClientVersion extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long clientVersionId;
    private String channel;
    private String platform;
    private String versionName;
    private String versionCode;
    private String buildNo;
    private String downloadUrl;
    private String releaseNotes;
    private String displayName;
    private String shortLabel;
    private String iconUrl;
    private String heroImageUrl;
    private String introImageUrl;
    private String summaryText;
    private String ctaText;
    private Integer sortOrder;
    private String showInDownloadHub;
    private String forceUpdate;
    private String minSupportedVersion;
    private String isCurrent;
    private String status;

    public Long getClientVersionId() { return clientVersionId; }
    public void setClientVersionId(Long clientVersionId) { this.clientVersionId = clientVersionId; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }
    public String getVersionName() { return versionName; }
    public void setVersionName(String versionName) { this.versionName = versionName; }
    public String getVersionCode() { return versionCode; }
    public void setVersionCode(String versionCode) { this.versionCode = versionCode; }
    public String getBuildNo() { return buildNo; }
    public void setBuildNo(String buildNo) { this.buildNo = buildNo; }
    public String getDownloadUrl() { return downloadUrl; }
    public void setDownloadUrl(String downloadUrl) { this.downloadUrl = downloadUrl; }
    public String getReleaseNotes() { return releaseNotes; }
    public void setReleaseNotes(String releaseNotes) { this.releaseNotes = releaseNotes; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getShortLabel() { return shortLabel; }
    public void setShortLabel(String shortLabel) { this.shortLabel = shortLabel; }
    public String getIconUrl() { return iconUrl; }
    public void setIconUrl(String iconUrl) { this.iconUrl = iconUrl; }
    public String getHeroImageUrl() { return heroImageUrl; }
    public void setHeroImageUrl(String heroImageUrl) { this.heroImageUrl = heroImageUrl; }
    public String getIntroImageUrl() { return introImageUrl; }
    public void setIntroImageUrl(String introImageUrl) { this.introImageUrl = introImageUrl; }
    public String getSummaryText() { return summaryText; }
    public void setSummaryText(String summaryText) { this.summaryText = summaryText; }
    public String getCtaText() { return ctaText; }
    public void setCtaText(String ctaText) { this.ctaText = ctaText; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getShowInDownloadHub() { return showInDownloadHub; }
    public void setShowInDownloadHub(String showInDownloadHub) { this.showInDownloadHub = showInDownloadHub; }
    public String getForceUpdate() { return forceUpdate; }
    public void setForceUpdate(String forceUpdate) { this.forceUpdate = forceUpdate; }
    public String getMinSupportedVersion() { return minSupportedVersion; }
    public void setMinSupportedVersion(String minSupportedVersion) { this.minSupportedVersion = minSupportedVersion; }
    public String getIsCurrent() { return isCurrent; }
    public void setIsCurrent(String isCurrent) { this.isCurrent = isCurrent; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
