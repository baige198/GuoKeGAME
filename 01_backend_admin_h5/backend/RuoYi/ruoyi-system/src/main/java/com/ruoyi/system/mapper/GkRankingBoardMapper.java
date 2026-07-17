package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GkRankingBoard;

public interface GkRankingBoardMapper
{
    GkRankingBoard selectRankingBoardById(Long boardId);
    List<GkRankingBoard> selectRankingBoardList(GkRankingBoard board);
    int insertRankingBoard(GkRankingBoard board);
    int updateRankingBoard(GkRankingBoard board);
    int deleteRankingBoardByIds(String[] boardIds);
}
