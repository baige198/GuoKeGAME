package com.ruoyi.system.domain;

public class GkDashboardBoardCard
{
    private Long boardId;
    private String boardName;
    private String boardType;
    private String status;
    private Long entryCount;
    private String statusText;
    private String statusClass;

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

    public String getBoardType()
    {
        return boardType;
    }

    public void setBoardType(String boardType)
    {
        this.boardType = boardType;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public Long getEntryCount()
    {
        return entryCount;
    }

    public void setEntryCount(Long entryCount)
    {
        this.entryCount = entryCount;
    }

    public String getStatusText()
    {
        return statusText;
    }

    public void setStatusText(String statusText)
    {
        this.statusText = statusText;
    }

    public String getStatusClass()
    {
        return statusClass;
    }

    public void setStatusClass(String statusClass)
    {
        this.statusClass = statusClass;
    }
}
