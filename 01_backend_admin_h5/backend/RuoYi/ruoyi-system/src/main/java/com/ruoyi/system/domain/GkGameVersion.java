package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;
import com.ruoyi.common.core.domain.BaseEntity;

public class GkGameVersion extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long versionId;
    private Long gameId;
    private String gameName;
    private String versionName;
    private String versionCode;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date releaseDate;
    private String changelog;
    private String fileSizeText;
    private Long downloadPolicyId;
    private String policyName;
    private String isCurrent;
    private String status;

    public Long getVersionId() { return versionId; }
    public void setVersionId(Long versionId) { this.versionId = versionId; }
    public Long getGameId() { return gameId; }
    public void setGameId(Long gameId) { this.gameId = gameId; }
    public String getGameName() { return gameName; }
    public void setGameName(String gameName) { this.gameName = gameName; }
    public String getVersionName() { return versionName; }
    public void setVersionName(String versionName) { this.versionName = versionName; }
    public String getVersionCode() { return versionCode; }
    public void setVersionCode(String versionCode) { this.versionCode = versionCode; }
    public Date getReleaseDate() { return releaseDate; }
    public void setReleaseDate(Date releaseDate) { this.releaseDate = releaseDate; }
    public String getChangelog() { return changelog; }
    public void setChangelog(String changelog) { this.changelog = changelog; }
    public String getFileSizeText() { return fileSizeText; }
    public void setFileSizeText(String fileSizeText) { this.fileSizeText = fileSizeText; }
    public Long getDownloadPolicyId() { return downloadPolicyId; }
    public void setDownloadPolicyId(Long downloadPolicyId) { this.downloadPolicyId = downloadPolicyId; }
    public String getPolicyName() { return policyName; }
    public void setPolicyName(String policyName) { this.policyName = policyName; }
    public String getIsCurrent() { return isCurrent; }
    public void setIsCurrent(String isCurrent) { this.isCurrent = isCurrent; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
