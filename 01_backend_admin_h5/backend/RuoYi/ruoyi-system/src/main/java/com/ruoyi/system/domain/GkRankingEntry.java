package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;

public class GkRankingEntry extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long entryId;
    private Long boardId;
    private String boardName;
    private Long gameId;
    private String gameName;
    private Integer rankNo;
    private BigDecimal score;
    private Integer manualWeight;
    private String recommendText;
    private String displayCoverUrl;
    private String displayScene;
    private String status;
    private String effectiveAt;

    public Long getEntryId()
    {
        return entryId;
    }

    public void setEntryId(Long entryId)
    {
        this.entryId = entryId;
    }

    public Long getBoardId()
    {
        return boardId;
    }

    public void setBoardId(Long boardId)
    {
        this.boardId = boardId;
    }

    public String getBoardName()
    {
        return boardName;
    }

    public void setBoardName(String boardName)
    {
        this.boardName = boardName;
    }

    public Long getGameId()
    {
        return gameId;
    }

    public void setGameId(Long gameId)
    {
        this.gameId = gameId;
    }

    public String getGameName()
    {
        return gameName;
    }

    public void setGameName(String gameName)
    {
        this.gameName = gameName;
    }

    public Integer getRankNo()
    {
        return rankNo;
    }

    public void setRankNo(Integer rankNo)
    {
        this.rankNo = rankNo;
    }

    public BigDecimal getScore()
    {
        return score;
    }

    public void setScore(BigDecimal score)
    {
        this.score = score;
    }

    public Integer getManualWeight()
    {
        return manualWeight;
    }

    public void setManualWeight(Integer manualWeight)
    {
        this.manualWeight = manualWeight;
    }

    public String getRecommendText()
    {
        return recommendText;
    }

    public void setRecommendText(String recommendText)
    {
        this.recommendText = recommendText;
    }

    public String getDisplayCoverUrl()
    {
        return displayCoverUrl;
    }

    public void setDisplayCoverUrl(String displayCoverUrl)
    {
        this.displayCoverUrl = displayCoverUrl;
    }

    public String getDisplayScene()
    {
        return displayScene;
    }

    public void setDisplayScene(String displayScene)
    {
        this.displayScene = displayScene;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getEffectiveAt()
    {
        return effectiveAt;
    }

    public void setEffectiveAt(String effectiveAt)
    {
        this.effectiveAt = effectiveAt;
    }
}
