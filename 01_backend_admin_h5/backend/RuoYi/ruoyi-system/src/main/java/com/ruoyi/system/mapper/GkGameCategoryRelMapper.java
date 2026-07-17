package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GkGameCategoryRel;

public interface GkGameCategoryRelMapper
{
    int insertGameCategoryRel(GkGameCategoryRel rel);

    int deleteGameCategoryRelByGameId(Long gameId);

    List<Long> selectCategoryIdsByGameId(Long gameId);

    List<Long> selectGameIdsByCategoryId(Long categoryId);
}
