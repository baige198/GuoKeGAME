package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkRankingEntry;

public interface IGkRankingEntryService
{
    GkRankingEntry selectRankingEntryById(Long entryId);

    void syncAlgorithmRankingEntries();

    List<GkRankingEntry> selectRankingEntryList(GkRankingEntry entry);

    int insertRankingEntry(GkRankingEntry entry);

    int updateRankingEntry(GkRankingEntry entry);

    int deleteRankingEntryByIds(String ids);
}
