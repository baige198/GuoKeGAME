package com.ruoyi.system.domain;

import java.util.Date;
import org.springframework.format.annotation.DateTimeFormat;
import com.ruoyi.common.core.domain.BaseEntity;

public class GkRemoteBanner extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long bannerId;
    private String bannerTitle;
    private String bannerLabel;
    private String bannerSummary;
    private String imageUrl;
    private String imageSourceType;
    private String targetUrl;
    private String buttonText;
    private String themeName;
    private String sourceType;
    private Long linkedGameId;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date activeFrom;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date activeTo;
    private String status;
    private Integer sortOrder;

    public Long getBannerId() { return bannerId; }
    public void setBannerId(Long bannerId) { this.bannerId = bannerId; }
    public String getBannerTitle() { return bannerTitle; }
    public void setBannerTitle(String bannerTitle) { this.bannerTitle = bannerTitle; }
    public String getBannerLabel() { return bannerLabel; }
    public void setBannerLabel(String bannerLabel) { this.bannerLabel = bannerLabel; }
    public String getBannerSummary() { return bannerSummary; }
    public void setBannerSummary(String bannerSummary) { this.bannerSummary = bannerSummary; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getImageSourceType() { return imageSourceType; }
    public void setImageSourceType(String imageSourceType) { this.imageSourceType = imageSourceType; }
    public String getTargetUrl() { return targetUrl; }
    public void setTargetUrl(String targetUrl) { this.targetUrl = targetUrl; }
    public String getButtonText() { return buttonText; }
    public void setButtonText(String buttonText) { this.buttonText = buttonText; }
    public String getThemeName() { return themeName; }
    public void setThemeName(String themeName) { this.themeName = themeName; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public Long getLinkedGameId() { return linkedGameId; }
    public void setLinkedGameId(Long linkedGameId) { this.linkedGameId = linkedGameId; }
    public Date getActiveFrom() { return activeFrom; }
    public void setActiveFrom(Date activeFrom) { this.activeFrom = activeFrom; }
    public Date getActiveTo() { return activeTo; }
    public void setActiveTo(Date activeTo) { this.activeTo = activeTo; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
