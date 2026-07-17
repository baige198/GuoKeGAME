package com.ruoyi.system.domain;

public class GkDashboardCategoryCard
{
    private Long categoryId;
    private String categoryName;
    private Long gameCount;
    private Long publishedCount;
    private Integer progressPercent;

    public Long getCategoryId()
    {
        return categoryId;
    }

    public void setCategoryId(Long categoryId)
    {
        this.categoryId = categoryId;
    }

    public String getCategoryName()
    {
        return categoryName;
    }

    public void setCategoryName(String categoryName)
    {
        this.categoryName = categoryName;
    }

    public Long getGameCount()
    {
        return gameCount;
    }

    public void setGameCount(Long gameCount)
    {
        this.gameCount = gameCount;
    }

    public Long getPublishedCount()
    {
        return publishedCount;
    }

    public void setPublishedCount(Long publishedCount)
    {
        this.publishedCount = publishedCount;
    }

    public Integer getProgressPercent()
    {
        return progressPercent;
    }

    public void setProgressPercent(Integer progressPercent)
    {
        this.progressPercent = progressPercent;
    }
}
