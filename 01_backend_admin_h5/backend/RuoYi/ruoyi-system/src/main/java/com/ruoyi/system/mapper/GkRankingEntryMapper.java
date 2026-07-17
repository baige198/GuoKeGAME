package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GkRankingEntry;

public interface GkRankingEntryMapper
{
    GkRankingEntry selectRankingEntryById(Long entryId);

    List<GkRankingEntry> selectRankingEntryList(GkRankingEntry entry);

    int insertRankingEntry(GkRankingEntry entry);

    int updateRankingEntry(GkRankingEntry entry);

    int deleteRankingEntryByIds(String[] entryIds);

    int deleteRankingEntryByGameId(Long gameId);
}
