package com.ruoyi.system.domain;

import java.util.Date;

public class GkDashboardOnlineUserCard
{
    private String loginName;
    private String ipaddr;
    private String browser;
    private String os;
    private Date lastAccessTime;
    private String lastAccessTimeText;

    public String getLoginName()
    {
        return loginName;
    }

    public void setLoginName(String loginName)
    {
        this.loginName = loginName;
    }

    public String getIpaddr()
    {
        return ipaddr;
    }

    public void setIpaddr(String ipaddr)
    {
        this.ipaddr = ipaddr;
    }

    public String getBrowser()
    {
        return browser;
    }

    public void setBrowser(String browser)
    {
        this.browser = browser;
    }

    public String getOs()
    {
        return os;
    }

    public void setOs(String os)
    {
        this.os = os;
    }

    public Date getLastAccessTime()
    {
        return lastAccessTime;
    }

    public void setLastAccessTime(Date lastAccessTime)
    {
        this.lastAccessTime = lastAccessTime;
    }

    public String getLastAccessTimeText()
    {
        return lastAccessTimeText;
    }

    public void setLastAccessTimeText(String lastAccessTimeText)
    {
        this.lastAccessTimeText = lastAccessTimeText;
    }
}
