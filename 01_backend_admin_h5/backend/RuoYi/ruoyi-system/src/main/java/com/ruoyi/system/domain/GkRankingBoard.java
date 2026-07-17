package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GkRankingBoard extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long boardId;
    private String boardName;
    private String boardType;
    private String description;
    private String coverUrl;
    private String status;
    private Integer sortOrder;
    private String publishStartAt;
    private String publishEndAt;

    public Long getBoardId() { return boardId; }
    public void setBoardId(Long boardId) { this.boardId = boardId; }
    public String getBoardName() { return boardName; }
    public void setBoardName(String boardName) { this.boardName = boardName; }
    public String getBoardType() { return boardType; }
    public void setBoardType(String boardType) { this.boardType = boardType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getPublishStartAt() { return publishStartAt; }
    public void setPublishStartAt(String publishStartAt) { this.publishStartAt = publishStartAt; }
    public String getPublishEndAt() { return publishEndAt; }
    public void setPublishEndAt(String publishEndAt) { this.publishEndAt = publishEndAt; }
}
