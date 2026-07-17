package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GkGameAsset;

public interface GkGameAssetMapper
{
    int insertGameAsset(GkGameAsset gameAsset);
    List<GkGameAsset> selectGameAssetByGameIdAndType(Long gameId, String assetType);
    int deleteGameAssetByGameIdAndType(Long gameId, String assetType);
    int deleteGameAssetByGameId(Long gameId);
}
