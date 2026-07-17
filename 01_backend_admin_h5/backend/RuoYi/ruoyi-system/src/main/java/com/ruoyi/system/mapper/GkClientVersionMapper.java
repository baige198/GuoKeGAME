package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GkClientVersion;

public interface GkClientVersionMapper
{
    GkClientVersion selectClientVersionById(Long clientVersionId);
    List<GkClientVersion> selectClientVersionList(GkClientVersion clientVersion);
    int insertClientVersion(GkClientVersion clientVersion);
    int updateClientVersion(GkClientVersion clientVersion);
    int deleteClientVersionByIds(String[] clientVersionIds);
}
