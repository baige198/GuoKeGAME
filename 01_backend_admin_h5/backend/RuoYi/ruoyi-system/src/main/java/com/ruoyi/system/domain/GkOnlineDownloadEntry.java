package com.ruoyi.system.domain;

public class GkOnlineDownloadEntry
{
    private String fid;
    private String fileName;
    private String relativePath;
    private String directUrl;
    private long size;

    public String getFid()
    {
        return fid;
    }

    public void setFid(String fid)
    {
        this.fid = fid;
    }

    public String getFileName()
    {
        return fileName;
    }

    public void setFileName(String fileName)
    {
        this.fileName = fileName;
    }

    public String getRelativePath()
    {
        return relativePath;
    }

    public void setRelativePath(String relativePath)
    {
        this.relativePath = relativePath;
    }

    public String getDirectUrl()
    {
        return directUrl;
    }

    public void setDirectUrl(String directUrl)
    {
        this.directUrl = directUrl;
    }

    public long getSize()
    {
        return size;
    }

    public void setSize(long size)
    {
        this.size = size;
    }
}
