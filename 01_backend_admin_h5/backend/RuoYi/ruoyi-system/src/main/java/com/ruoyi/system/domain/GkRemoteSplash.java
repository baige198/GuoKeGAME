package com.ruoyi.system.domain;

import java.util.Date;
import org.springframework.format.annotation.DateTimeFormat;
import com.ruoyi.common.core.domain.BaseEntity;

public class GkRemoteSplash extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long splashId;
    private String splashTitle;
    private String imageUrl;
    private String imageSourceType;
    private String targetUrl;
    private String cycleType;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date activeFrom;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date activeTo;
    private String status;
    private Integer sortOrder;

    public Long getSplashId() { return splashId; }
    public void setSplashId(Long splashId) { this.splashId = splashId; }
    public String getSplashTitle() { return splashTitle; }
    public void setSplashTitle(String splashTitle) { this.splashTitle = splashTitle; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getImageSourceType() { return imageSourceType; }
    public void setImageSourceType(String imageSourceType) { this.imageSourceType = imageSourceType; }
    public String getTargetUrl() { return targetUrl; }
    public void setTargetUrl(String targetUrl) { this.targetUrl = targetUrl; }
    public String getCycleType() { return cycleType; }
    public void setCycleType(String cycleType) { this.cycleType = cycleType; }
    public Date getActiveFrom() { return activeFrom; }
    public void setActiveFrom(Date activeFrom) { this.activeFrom = activeFrom; }
    public Date getActiveTo() { return activeTo; }
    public void setActiveTo(Date activeTo) { this.activeTo = activeTo; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
