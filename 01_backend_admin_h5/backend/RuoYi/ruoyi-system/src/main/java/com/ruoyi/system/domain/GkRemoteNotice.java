package com.ruoyi.system.domain;

import java.util.Date;
import org.springframework.format.annotation.DateTimeFormat;
import com.ruoyi.common.core.domain.BaseEntity;

public class GkRemoteNotice extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long remoteNoticeId;
    private String noticeTitle;
    private String noticeSummary;
    private String imageUrl;
    private String imageSourceType;
    private String buttonText;
    private String targetUrl;
    private String frequencyMode;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date activeFrom;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date activeTo;
    private String status;
    private Integer sortOrder;

    public Long getRemoteNoticeId() { return remoteNoticeId; }
    public void setRemoteNoticeId(Long remoteNoticeId) { this.remoteNoticeId = remoteNoticeId; }
    public String getNoticeTitle() { return noticeTitle; }
    public void setNoticeTitle(String noticeTitle) { this.noticeTitle = noticeTitle; }
    public String getNoticeSummary() { return noticeSummary; }
    public void setNoticeSummary(String noticeSummary) { this.noticeSummary = noticeSummary; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getImageSourceType() { return imageSourceType; }
    public void setImageSourceType(String imageSourceType) { this.imageSourceType = imageSourceType; }
    public String getButtonText() { return buttonText; }
    public void setButtonText(String buttonText) { this.buttonText = buttonText; }
    public String getTargetUrl() { return targetUrl; }
    public void setTargetUrl(String targetUrl) { this.targetUrl = targetUrl; }
    public String getFrequencyMode() { return frequencyMode; }
    public void setFrequencyMode(String frequencyMode) { this.frequencyMode = frequencyMode; }
    public Date getActiveFrom() { return activeFrom; }
    public void setActiveFrom(Date activeFrom) { this.activeFrom = activeFrom; }
    public Date getActiveTo() { return activeTo; }
    public void setActiveTo(Date activeTo) { this.activeTo = activeTo; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
