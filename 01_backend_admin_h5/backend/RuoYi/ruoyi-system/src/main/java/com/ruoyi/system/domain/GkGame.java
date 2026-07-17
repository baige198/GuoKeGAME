package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;

public class GkGame extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long gameId;
    private String gameName;
    private String subName;
    private String summary;
    private String description;
    private String coverUrl;
    private String iconUrl;
    private String screenshotUrlsText;
    private String tagText;
    private Long primaryCategoryId;
    private String categoryName;
    private Long sourceSiteId;
    private String sourceSiteName;
    private String sourceType;
    private String sourceUrl;
    private String sourceKeyword;
    private String developerName;
    private String publisherName;
    private String platformText;
    private String languageText;
    private String publishYear;
    private String gameTypeText;
    private String systemRequirementText;
    private String techSpecText;
    private BigDecimal scoreValue;
    private String autoFillStatus;
    private String publishStatus;
    private String recommendStatus;
    private Long currentVersionId;
    private String initialVersionName;
    private String initialVersionCode;
    private String initialFileSizeText;
    private Long initialDownloadPolicyId;
    private String primaryDownloadUrl;
    private String primaryExtractCode;
    private String primaryDownloadProvider;

    public Long getGameId() { return gameId; }
    public void setGameId(Long gameId) { this.gameId = gameId; }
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
    public String getScreenshotUrlsText() { return screenshotUrlsText; }
    public void setScreenshotUrlsText(String screenshotUrlsText) { this.screenshotUrlsText = screenshotUrlsText; }
    public String getTagText() { return tagText; }
    public void setTagText(String tagText) { this.tagText = tagText; }
    public Long getPrimaryCategoryId() { return primaryCategoryId; }
    public void setPrimaryCategoryId(Long primaryCategoryId) { this.primaryCategoryId = primaryCategoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public Long getSourceSiteId() { return sourceSiteId; }
    public void setSourceSiteId(Long sourceSiteId) { this.sourceSiteId = sourceSiteId; }
    public String getSourceSiteName() { return sourceSiteName; }
    public void setSourceSiteName(String sourceSiteName) { this.sourceSiteName = sourceSiteName; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public String getSourceKeyword() { return sourceKeyword; }
    public void setSourceKeyword(String sourceKeyword) { this.sourceKeyword = sourceKeyword; }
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
    public String getAutoFillStatus() { return autoFillStatus; }
    public void setAutoFillStatus(String autoFillStatus) { this.autoFillStatus = autoFillStatus; }
    public String getPublishStatus() { return publishStatus; }
    public void setPublishStatus(String publishStatus) { this.publishStatus = publishStatus; }
    public String getRecommendStatus() { return recommendStatus; }
    public void setRecommendStatus(String recommendStatus) { this.recommendStatus = recommendStatus; }
    public Long getCurrentVersionId() { return currentVersionId; }
    public void setCurrentVersionId(Long currentVersionId) { this.currentVersionId = currentVersionId; }
    public String getInitialVersionName() { return initialVersionName; }
    public void setInitialVersionName(String initialVersionName) { this.initialVersionName = initialVersionName; }
    public String getInitialVersionCode() { return initialVersionCode; }
    public void setInitialVersionCode(String initialVersionCode) { this.initialVersionCode = initialVersionCode; }
    public String getInitialFileSizeText() { return initialFileSizeText; }
    public void setInitialFileSizeText(String initialFileSizeText) { this.initialFileSizeText = initialFileSizeText; }
    public Long getInitialDownloadPolicyId() { return initialDownloadPolicyId; }
    public void setInitialDownloadPolicyId(Long initialDownloadPolicyId) { this.initialDownloadPolicyId = initialDownloadPolicyId; }
    public String getPrimaryDownloadUrl() { return primaryDownloadUrl; }
    public void setPrimaryDownloadUrl(String primaryDownloadUrl) { this.primaryDownloadUrl = primaryDownloadUrl; }
    public String getPrimaryExtractCode() { return primaryExtractCode; }
    public void setPrimaryExtractCode(String primaryExtractCode) { this.primaryExtractCode = primaryExtractCode; }
    public String getPrimaryDownloadProvider() { return primaryDownloadProvider; }
    public void setPrimaryDownloadProvider(String primaryDownloadProvider) { this.primaryDownloadProvider = primaryDownloadProvider; }
}
