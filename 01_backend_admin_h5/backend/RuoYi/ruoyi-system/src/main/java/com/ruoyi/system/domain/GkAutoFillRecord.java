package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GkAutoFillRecord extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long fillRecordId;
    private Long gameId;
    private String gameName;
    private String sourceMode;
    private Long sourceSiteId;
    private String sourceSiteName;
    private String inputName;
    private String inputDownloadUrl;
    private String inputSourceUrl;
    private String inputKeyword;
    private String matchedUrl;
    private String fillResultJson;
    private String fillStatus;
    private String reviewStatus;
    private String reviewNote;

    public Long getFillRecordId() { return fillRecordId; }
    public void setFillRecordId(Long fillRecordId) { this.fillRecordId = fillRecordId; }
    public Long getGameId() { return gameId; }
    public void setGameId(Long gameId) { this.gameId = gameId; }
    public String getGameName() { return gameName; }
    public void setGameName(String gameName) { this.gameName = gameName; }
    public String getSourceMode() { return sourceMode; }
    public void setSourceMode(String sourceMode) { this.sourceMode = sourceMode; }
    public Long getSourceSiteId() { return sourceSiteId; }
    public void setSourceSiteId(Long sourceSiteId) { this.sourceSiteId = sourceSiteId; }
    public String getSourceSiteName() { return sourceSiteName; }
    public void setSourceSiteName(String sourceSiteName) { this.sourceSiteName = sourceSiteName; }
    public String getInputName() { return inputName; }
    public void setInputName(String inputName) { this.inputName = inputName; }
    public String getInputDownloadUrl() { return inputDownloadUrl; }
    public void setInputDownloadUrl(String inputDownloadUrl) { this.inputDownloadUrl = inputDownloadUrl; }
    public String getInputSourceUrl() { return inputSourceUrl; }
    public void setInputSourceUrl(String inputSourceUrl) { this.inputSourceUrl = inputSourceUrl; }
    public String getInputKeyword() { return inputKeyword; }
    public void setInputKeyword(String inputKeyword) { this.inputKeyword = inputKeyword; }
    public String getMatchedUrl() { return matchedUrl; }
    public void setMatchedUrl(String matchedUrl) { this.matchedUrl = matchedUrl; }
    public String getFillResultJson() { return fillResultJson; }
    public void setFillResultJson(String fillResultJson) { this.fillResultJson = fillResultJson; }
    public String getFillStatus() { return fillStatus; }
    public void setFillStatus(String fillStatus) { this.fillStatus = fillStatus; }
    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }
    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }
}
