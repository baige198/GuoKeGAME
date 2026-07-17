package com.ruoyi.system.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GkOnlineDownloadResult
{
    private boolean available;
    private String code;
    private String detail;
    private String shareUrl;
    private String directUrl;
    private String provider;
    private String sourceType;
    private boolean packageDownload;
    private String packageName;
    private List<GkOnlineDownloadEntry> packageEntries;
    private Map<String, String> downloadHeaders = new LinkedHashMap<String, String>();

    public boolean isAvailable()
    {
        return available;
    }

    public void setAvailable(boolean available)
    {
        this.available = available;
    }

    public String getCode()
    {
        return code;
    }

    public void setCode(String code)
    {
        this.code = code;
    }

    public String getDetail()
    {
        return detail;
    }

    public void setDetail(String detail)
    {
        this.detail = detail;
    }

    public String getShareUrl()
    {
        return shareUrl;
    }

    public void setShareUrl(String shareUrl)
    {
        this.shareUrl = shareUrl;
    }

    public String getDirectUrl()
    {
        return directUrl;
    }

    public void setDirectUrl(String directUrl)
    {
        this.directUrl = directUrl;
    }

    public String getProvider()
    {
        return provider;
    }

    public void setProvider(String provider)
    {
        this.provider = provider;
    }

    public String getSourceType()
    {
        return sourceType;
    }

    public void setSourceType(String sourceType)
    {
        this.sourceType = sourceType;
    }

    public boolean isPackageDownload()
    {
        return packageDownload;
    }

    public void setPackageDownload(boolean packageDownload)
    {
        this.packageDownload = packageDownload;
    }

    public String getPackageName()
    {
        return packageName;
    }

    public void setPackageName(String packageName)
    {
        this.packageName = packageName;
    }

    public List<GkOnlineDownloadEntry> getPackageEntries()
    {
        return packageEntries;
    }

    public void setPackageEntries(List<GkOnlineDownloadEntry> packageEntries)
    {
        this.packageEntries = packageEntries;
    }

    public Map<String, String> getDownloadHeaders()
    {
        return downloadHeaders;
    }

    public void setDownloadHeaders(Map<String, String> downloadHeaders)
    {
        this.downloadHeaders = downloadHeaders == null ? new LinkedHashMap<String, String>() : downloadHeaders;
    }
}
