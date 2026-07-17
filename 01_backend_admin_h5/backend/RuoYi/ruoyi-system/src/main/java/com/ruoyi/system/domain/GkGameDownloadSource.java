package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GkGameDownloadSource extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long downloadSourceId;
    private Long versionId;
    private String providerName;
    private String providerType;
    private String downloadUrl;
    private String extractCode;
    private String backupUrl;
    private Integer priority;
    private String isActive;
    private String checkStatus;

    public Long getDownloadSourceId() { return downloadSourceId; }
    public void setDownloadSourceId(Long downloadSourceId) { this.downloadSourceId = downloadSourceId; }
    public Long getVersionId() { return versionId; }
    public void setVersionId(Long versionId) { this.versionId = versionId; }
    public String getProviderName() { return providerName; }
    public void setProviderName(String providerName) { this.providerName = providerName; }
    public String getProviderType() { return providerType; }
    public void setProviderType(String providerType) { this.providerType = providerType; }
    public String getDownloadUrl() { return downloadUrl; }
    public void setDownloadUrl(String downloadUrl) { this.downloadUrl = downloadUrl; }
    public String getExtractCode() { return extractCode; }
    public void setExtractCode(String extractCode) { this.extractCode = extractCode; }
    public String getBackupUrl() { return backupUrl; }
    public void setBackupUrl(String backupUrl) { this.backupUrl = backupUrl; }
    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }
    public String getIsActive() { return isActive; }
    public void setIsActive(String isActive) { this.isActive = isActive; }
    public String getCheckStatus() { return checkStatus; }
    public void setCheckStatus(String checkStatus) { this.checkStatus = checkStatus; }
}
