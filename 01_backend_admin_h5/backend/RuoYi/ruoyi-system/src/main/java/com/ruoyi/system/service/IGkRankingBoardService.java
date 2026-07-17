package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkRankingBoard;

public interface IGkRankingBoardService
{
    GkRankingBoard selectRankingBoardById(Long boardId);
    List<GkRankingBoard> selectRankingBoardList(GkRankingBoard board);
    int insertRankingBoard(GkRankingBoard board);
    int updateRankingBoard(GkRankingBoard board);
    int deleteRankingBoardByIds(String ids);
}
