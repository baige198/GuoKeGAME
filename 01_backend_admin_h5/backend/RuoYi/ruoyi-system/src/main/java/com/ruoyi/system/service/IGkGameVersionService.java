package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkGameVersion;

public interface IGkGameVersionService
{
    GkGameVersion selectGameVersionById(Long versionId);
    List<GkGameVersion> selectGameVersionList(GkGameVersion gameVersion);
    int insertGameVersion(GkGameVersion gameVersion);
    int updateGameVersion(GkGameVersion gameVersion);
    int deleteGameVersionByIds(String ids);
}
