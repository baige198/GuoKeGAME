package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GkGameVersion;

public interface GkGameVersionMapper
{
    GkGameVersion selectGameVersionById(Long versionId);
    List<GkGameVersion> selectGameVersionList(GkGameVersion gameVersion);
    int insertGameVersion(GkGameVersion gameVersion);
    int updateGameVersion(GkGameVersion gameVersion);
    int deleteGameVersionByGameId(Long gameId);
    int deleteGameVersionByIds(String[] versionIds);
}
