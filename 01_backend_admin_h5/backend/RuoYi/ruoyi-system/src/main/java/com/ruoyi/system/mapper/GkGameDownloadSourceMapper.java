package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.GkGameDownloadSource;

public interface GkGameDownloadSourceMapper
{
    int insertGameDownloadSource(GkGameDownloadSource gameDownloadSource);
    int deleteGameDownloadSourceByVersionId(Long versionId);
}
