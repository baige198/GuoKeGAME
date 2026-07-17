package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GkGameCategoryRel extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long relId;
    private Long gameId;
    private Long categoryId;
    private String isPrimary;
    private Integer sortOrder;

    public Long getRelId()
    {
        return relId;
    }

    public void setRelId(Long relId)
    {
        this.relId = relId;
    }

    public Long getGameId()
    {
        return gameId;
    }

    public void setGameId(Long gameId)
    {
        this.gameId = gameId;
    }

    public Long getCategoryId()
    {
        return categoryId;
    }

    public void setCategoryId(Long categoryId)
    {
        this.categoryId = categoryId;
    }

    public String getIsPrimary()
    {
        return isPrimary;
    }

    public void setIsPrimary(String isPrimary)
    {
        this.isPrimary = isPrimary;
    }

    public Integer getSortOrder()
    {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder)
    {
        this.sortOrder = sortOrder;
    }
}
