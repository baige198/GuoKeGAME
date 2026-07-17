package com.ruoyi.system.domain;

import java.util.Date;

public class GkDashboardTrendPoint
{
    private Date statDate;
    private Long activeCount;
    private String dayLabel;
    private Double xPercent;
    private Double yPercent;

    public Date getStatDate()
    {
        return statDate;
    }

    public void setStatDate(Date statDate)
    {
        this.statDate = statDate;
    }

    public Long getActiveCount()
    {
        return activeCount;
    }

    public void setActiveCount(Long activeCount)
    {
        this.activeCount = activeCount;
    }

    public String getDayLabel()
    {
        return dayLabel;
    }

    public void setDayLabel(String dayLabel)
    {
        this.dayLabel = dayLabel;
    }

    public Double getXPercent()
    {
        return xPercent;
    }

    public void setXPercent(Double xPercent)
    {
        this.xPercent = xPercent;
    }

    public Double getYPercent()
    {
        return yPercent;
    }

    public void setYPercent(Double yPercent)
    {
        this.yPercent = yPercent;
    }
}
