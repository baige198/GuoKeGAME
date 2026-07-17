package com.ruoyi.system.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class GkScrapePayload implements Serializable
{
    private static final long serialVersionUID = 1L;

    private String sourceSiteCode;
    private String sourceSiteName;
    private String matchedUrl;
    private String gameName;
    private String subName;
    private String summary;
    private String description;
    private String coverUrl;
    private String iconUrl;
    private List<String> screenshotUrls = new ArrayList<String>();
    private String tagText;
    private String developerName;
    private String publisherName;
    private String platformText;
    private String languageText;
    private String publishYear;
    private String gameTypeText;
    private String systemRequirementText;
    private String techSpecText;
    private BigDecimal scoreValue;
    private String initialVersionName;
    private String initialVersionCode;
    private String initialFileSizeText;
    private String primaryDownloadUrl;
    private String primaryExtractCode;
    private String primaryDownloadProvider;
    private String parserName;
    private String parserNote;

    public String getSourceSiteCode() { return sourceSiteCode; }
    public void setSourceSiteCode(String sourceSiteCode) { this.sourceSiteCode = sourceSiteCode; }
    public String getSourceSiteName() { return sourceSiteName; }
    public void setSourceSiteName(String sourceSiteName) { this.sourceSiteName = sourceSiteName; }
    public String getMatchedUrl() { return matchedUrl; }
    public void setMatchedUrl(String matchedUrl) { this.matchedUrl = matchedUrl; }
    public String getGameName() { return gameName; }
    public void setGameName(String gameName) { this.gameName = gameName; }
    public String getSubName() { return subName; }
    public void setSubName(String subName) { this.subName = subName; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    public String getIconUrl() { return iconUrl; }
    public void setIconUrl(String iconUrl) { this.iconUrl = iconUrl; }
    public List<String> getScreenshotUrls() { return screenshotUrls; }
    public void setScreenshotUrls(List<String> screenshotUrls) { this.screenshotUrls = screenshotUrls; }
    public String getTagText() { return tagText; }
    public void setTagText(String tagText) { this.tagText = tagText; }
    public String getDeveloperName() { return developerName; }
    public void setDeveloperName(String developerName) { this.developerName = developerName; }
    public String getPublisherName() { return publisherName; }
    public void setPublisherName(String publisherName) { this.publisherName = publisherName; }
    public String getPlatformText() { return platformText; }
    public void setPlatformText(String platformText) { this.platformText = platformText; }
    public String getLanguageText() { return languageText; }
    public void setLanguageText(String languageText) { this.languageText = languageText; }
    public String getPublishYear() { return publishYear; }
    public void setPublishYear(String publishYear) { this.publishYear = publishYear; }
    public String getGameTypeText() { return gameTypeText; }
    public void setGameTypeText(String gameTypeText) { this.gameTypeText = gameTypeText; }
    public String getSystemRequirementText() { return systemRequirementText; }
    public void setSystemRequirementText(String systemRequirementText) { this.systemRequirementText = systemRequirementText; }
    public String getTechSpecText() { return techSpecText; }
    public void setTechSpecText(String techSpecText) { this.techSpecText = techSpecText; }
    public BigDecimal getScoreValue() { return scoreValue; }
    public void setScoreValue(BigDecimal scoreValue) { this.scoreValue = scoreValue; }
    public String getInitialVersionName() { return initialVersionName; }
    public void setInitialVersionName(String initialVersionName) { this.initialVersionName = initialVersionName; }
    public String getInitialVersionCode() { return initialVersionCode; }
    public void setInitialVersionCode(String initialVersionCode) { this.initialVersionCode = initialVersionCode; }
    public String getInitialFileSizeText() { return initialFileSizeText; }
    public void setInitialFileSizeText(String initialFileSizeText) { this.initialFileSizeText = initialFileSizeText; }
    public String getPrimaryDownloadUrl() { return primaryDownloadUrl; }
    public void setPrimaryDownloadUrl(String primaryDownloadUrl) { this.primaryDownloadUrl = primaryDownloadUrl; }
    public String getPrimaryExtractCode() { return primaryExtractCode; }
    public void setPrimaryExtractCode(String primaryExtractCode) { this.primaryExtractCode = primaryExtractCode; }
    public String getPrimaryDownloadProvider() { return primaryDownloadProvider; }
    public void setPrimaryDownloadProvider(String primaryDownloadProvider) { this.primaryDownloadProvider = primaryDownloadProvider; }
    public String getParserName() { return parserName; }
    public void setParserName(String parserName) { this.parserName = parserName; }
    public String getParserNote() { return parserNote; }
    public void setParserNote(String parserNote) { this.parserNote = parserNote; }
}
